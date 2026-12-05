package com.xsdq.polaris.application.service;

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

import org.springframework.transaction.annotation.Transactional;

/**
 * 用户管理的应用服务: 用户列表、创建、修改、状态切换与删除.
 *
 * @author XiaoYu
 * @since 2026/12/5 22:25
 */
public class UserAppService {

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncryptor passwordEncryptor;
	private final UserSessionRevoker userSessionRevoker;

	public UserAppService(UserRepository userRepository,
						  RoleRepository roleRepository,
						  PasswordEncryptor passwordEncryptor,
						  UserSessionRevoker userSessionRevoker) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncryptor = passwordEncryptor;
		this.userSessionRevoker = userSessionRevoker;
	}

	@Transactional(readOnly = true)
	public PageData<UserRecordDTO> retrieveUsers(RetrieveUserQuery query) {
		PageData<User> page = userRepository.findPage(
				query.keyword(), query.status(), query.page(), query.size());
		List<UserRecordDTO> records = page.records()
				.stream()
				.map(user -> toRecord(user, user.getUserId().value()))
				.toList();
		return new PageData<>(records, page.page(), page.size(), page.total());
	}

	@Transactional(readOnly = true)
	public UserRecordDTO retrieveUser(long userId) {
		return toRecord(findUser(userId), userId);
	}

	@Transactional
	public UserRecordDTO createUser(CreateUserCommand command) {
		Account account = Account.of(command.account());
		// 原始密码合法性由领域策略校验(长度/字符组合); 账号唯一性由数据库唯一索引保证.
		RawPasswordValidatePolicy.defaultPolicy().validate(command.password());

		User user = User.create(
				UserId.of(0),
				command.nickname(),
				account,
				Password.of(passwordEncryptor.encode(command.password())),
				emailOf(command.email()),
				roleIdsOf(command.roleIds()),
				UserStatus.NORMAL,
				LocalDateTime.now());
		user.changeContact(command.contact());
		user.changeAddress(command.address());

		UserId userId = userRepository.save(user);
		return toRecord(user, userId.value());
	}

	@Transactional
	public UserRecordDTO updateUser(long userId, UpdateUserCommand command) {
		User user = findUser(userId);
		user.changeNickname(command.nickname());
		user.changeEmail(emailOf(command.email()));
		user.changeContact(command.contact());
		user.changeAddress(command.address());
		synchronizeRoles(user, roleIdsOf(command.roleIds()));

		userRepository.save(user);
		return toRecord(user, userId);
	}

	@Transactional
	public void changeStatus(long userId, ChangeUserStatusCommand command) {
		User user = findUser(userId);
		if (command.status() == UserStatus.NORMAL.getStatus()) {
			user.normal();
		} else if (command.status() == UserStatus.FROZEN.getStatus()) {
			user.frozen();
		} else {
			throw new BizException(BizCode.BAD_REQUEST, "不支持的用户状态");
		}
		userRepository.save(user);

		if (user.getStatus() == UserStatus.FROZEN) {
			// 冻结用户后立即吊销其登录会话.
			userSessionRevoker.revoke(userId);
		}
	}

	@Transactional
	public void deleteUser(long userId) {
		userRepository.remove(findUser(userId));
		userSessionRevoker.revoke(userId);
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

	private UserRecordDTO toRecord(User user, long userId) {
		Set<Long> roleIds = user.getRoleIds()
				.stream()
				.map(RoleId::value)
				.collect(Collectors.toSet());
		Set<String> roleNames = roleRepository.findByIds(user.getRoleIds())
				.stream()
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
