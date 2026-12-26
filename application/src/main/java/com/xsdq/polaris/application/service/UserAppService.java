package com.xsdq.polaris.application.service;

import com.xsdq.polaris.application.audit.AuditFacts;
import static com.xsdq.polaris.application.service.AuditFields.snapshot;

import com.xsdq.polaris.domain.policy.ManagementScope;
import java.util.Map;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.command.ChangeUserStatusCommand;
import com.xsdq.polaris.application.command.CreateUserCommand;
import com.xsdq.polaris.application.command.UpdateUserCommand;
import com.xsdq.polaris.application.dto.UserRecordDTO;
import com.xsdq.polaris.application.query.RetrieveUserQuery;
import com.xsdq.polaris.application.security.PasswordEncryptor;
import com.xsdq.polaris.application.security.UserSessionRevoker;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.user.Account;
import com.xsdq.polaris.domain.model.user.Email;
import com.xsdq.polaris.domain.model.user.Password;
import com.xsdq.polaris.domain.model.user.User;
import com.xsdq.polaris.domain.model.user.UserId;
import com.xsdq.polaris.domain.model.user.UserStatus;
import com.xsdq.polaris.domain.policy.RawPasswordValidatePolicy;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.domain.repository.UserRepository;

import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;

/**
 * 用户管理的应用服务: 用户列表、创建、修改、状态切换与删除.
 *
 * @author XiaoYu
 * @since 2026/12/5 22:25
 */
public class UserAppService {

	private final ManagementAccess access;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncryptor passwordEncryptor;
	private final UserSessionRevoker userSessionRevoker;

	public UserAppService(UserRepository userRepository,
						  RoleRepository roleRepository,
						  PasswordEncryptor passwordEncryptor,
						  UserSessionRevoker userSessionRevoker, ManagementAccess access) {
		this.access = access;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncryptor = passwordEncryptor;
		this.userSessionRevoker = userSessionRevoker;
	}

	@ReadTransaction
	public PageData<UserRecordDTO> retrieveUsers(RetrieveUserQuery query) {
		PageData<User> page = userRepository.findPage(
				query.keyword(), query.status(), query.page(), query.size());
		ManagementScope scope = access.current();
		var roles = roleIndex();
		List<UserRecordDTO> records = page.records()
				.stream()
				.map(user -> toRecord(user, user.getUserId().value(), scope, roles))
				.toList();
		return new PageData<>(records, page.page(), page.size(), page.total());
	}

	@ReadTransaction
	public UserRecordDTO retrieveUser(long userId) {
		return toRecord(findUser(userId), userId, access.current(), roleIndex());
	}

	@WriteTransaction(replayable = true)
	public UserRecordDTO createUser(CreateUserCommand command) {
		RawPasswordValidatePolicy.defaultPolicy().validate(command.password());
		Password encoded = Password.of(passwordEncryptor.encode(command.password()));
		ManagementScope scope = access.write("system:user:create");
		var roles = roleIndex();
		Set<RoleId> requested = roleIdsOf(command.roleIds());
		scope.checkRoles(UserId.of(0), Set.of(), requested, roles.values());
		Account account = Account.of(command.account());

		User user = User.create(
				UserId.of(0),
				command.nickname(),
				account,
				encoded,
				emailOf(command.email()),
				requested,
				UserStatus.NORMAL,
				LocalDateTime.now());
		user.changeContact(command.contact());
		user.changeAddress(command.address());

		UserId userId = userRepository.save(user);
		AuditFacts.change(userId.value(), java.util.Map.of(), snapshot(user));
		return toRecord(user, userId.value(), scope, roles);
	}

	@WriteTransaction(replayable = true)
	public UserRecordDTO updateUser(long userId, UpdateUserCommand command) {
		ManagementScope scope = access.write("system:user:update");
		var roles = roleIndex();
		User user = managed(userId, scope, roles);
		var before = snapshot(user);
		Set<RoleId> requested = command.roleIds() == null ? Set.copyOf(user.getRoleIds()) : roleIdsOf(command.roleIds());
		scope.checkRoles(user.getUserId(), user.getRoleIds(), requested, roles.values());
		protectAdministrator(user, requested, roles);
		user.changeNickname(command.nickname());
		user.changeEmail(emailOf(command.email()));
		user.changeContact(command.contact());
		user.changeAddress(command.address());
		synchronizeRoles(user, requested);

		userRepository.save(user);
		AuditFacts.change(userId, before, snapshot(user));
		return toRecord(user, userId, scope, roles);
	}

	@WriteTransaction(replayable = true)
	public void changeStatus(long userId, ChangeUserStatusCommand command) {
		ManagementScope scope = access.write("system:user:status");
		var roles = roleIndex();
		User user = managed(userId, scope, roles);
		var before = snapshot(user);
		if (command.status() == UserStatus.NORMAL.getStatus()) {
			user.normal();
		} else if (command.status() == UserStatus.FROZEN.getStatus()) {
			protectAdministrator(user, Set.of(), roles);
			user.frozen();
		} else {
			throw new BizException(BizCode.BAD_REQUEST, "不支持的用户状态");
		}
		userRepository.save(user);
		AuditFacts.change(userId, before, snapshot(user));

		if (user.getStatus() == UserStatus.FROZEN) {
			// 同事务推进会话版本，Redis 清理仅发生在提交之后。
			userSessionRevoker.revoke(user);
		}
	}

	@WriteTransaction(replayable = true)
	public void deleteUser(long userId) {
		ManagementScope scope = access.write("system:user:delete");
		var roles = roleIndex();
		User user = managed(userId, scope, roles);
		protectAdministrator(user, Set.of(), roles);
		userSessionRevoker.revoke(user);
		userRepository.remove(user);
		AuditFacts.change(userId, snapshot(user), java.util.Map.of());
	}

	private Map<RoleId, Role> roleIndex() {
		return roleRepository.findAll().stream().collect(Collectors.toMap(Role::getRoleId, role -> role));
	}

	private static boolean manageable(User user, ManagementScope scope, Map<RoleId, Role> roles) {
		return user.getRoleIds().stream().allMatch(id -> roles.containsKey(id) && scope.manages(roles.get(id)));
	}

	private User managed(long id, ManagementScope scope, Map<RoleId, Role> roles) {
		User user = findUser(id);
		ManagementScope.require(manageable(user, scope, roles), "用户超出管理范围");
		return user;
	}

	private void protectAdministrator(User user, Set<RoleId> retained, Map<RoleId, Role> roles) {
		for (RoleId id : user.getRoleIds()) {
			if (user.isNormal() && roles.get(id).isSystemAdmin() && !retained.contains(id)
					&& !userRepository.hasOtherActiveMember(id, user.getUserId())) {
				throw new IllegalArgumentException("必须保留至少一名启用的系统管理员");
			}
		}
	}

	private User findUser(long userId) {
		return userRepository.findById(UserId.of(userId))
				.orElseThrow(() -> new BizException(BizCode.USER_NOT_FOUND, "用户不存在"));
	}

	private void synchronizeRoles(User user, Set<RoleId> targetRoleIds) {
		Set<RoleId> currentRoleIds = new HashSet<>(user.getRoleIds());
		targetRoleIds.stream()
				.filter(roleId -> !currentRoleIds.contains(roleId))
				.forEach(user::assignRole);
		currentRoleIds.stream()
				.filter(roleId -> !targetRoleIds.contains(roleId))
				.forEach(user::removeRole);
	}

	private UserRecordDTO toRecord(User user, long userId, ManagementScope scope, Map<RoleId, Role> roles) {
		Set<Long> roleIds = user.getRoleIds()
				.stream()
				.map(RoleId::value)
				.collect(Collectors.toSet());
		Set<String> roleNames = user.getRoleIds().stream().map(roles::get).filter(java.util.Objects::nonNull)
				.map(Role::getName)
				.collect(Collectors.toSet());

		return new UserRecordDTO(
				userId,
				user.getAccount().value(),
				user.getNickname(),
				user.getEmail() == null ? null : user.getEmail().address(),
				user.getContact(),
				user.getAddress(),
				user.getAvatar(),
				user.getStatus().getStatus(),
				roleIds,
				roleNames,
				manageable(user, scope, roles),
				user.getCreateTime(),
				user.getUpdateTime());
	}

	private static Email emailOf(String email) {
		return email == null || email.isBlank() ? null : Email.of(email);
	}

	private static Set<RoleId> roleIdsOf(Set<Long> roleIds) {
		return roleIds == null
				? Set.of()
				: roleIds.stream().map(RoleId::of).collect(Collectors.toSet());
	}
}
