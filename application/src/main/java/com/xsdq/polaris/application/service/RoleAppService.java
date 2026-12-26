package com.xsdq.polaris.application.service;

import com.xsdq.polaris.application.audit.AuditFacts;
import static com.xsdq.polaris.application.service.AuditFields.snapshot;

import com.xsdq.polaris.domain.policy.ManagementScope;
import com.xsdq.polaris.domain.policy.PermissionGraph;
import com.xsdq.polaris.domain.repository.PermissionRepository;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.command.AssignRolePermissionsCommand;
import com.xsdq.polaris.application.command.CreateRoleCommand;
import com.xsdq.polaris.application.command.UpdateRoleCommand;
import com.xsdq.polaris.application.dto.RoleRecordDTO;
import com.xsdq.polaris.application.query.RetrieveRoleQuery;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleEntity;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.role.RoleStatus;
import com.xsdq.polaris.domain.repository.RoleRepository;

import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;

/**
 * 角色管理的应用服务: 角色列表、创建、修改、状态切换、删除与权限分配.
 *
 * @author XiaoYu
 * @since 2026/12/5 22:30
 */
public class RoleAppService {

	private final RoleRepository roleRepository;

	private final ManagementAccess access;
	private final PermissionRepository permissions;

	public RoleAppService(RoleRepository roleRepository, ManagementAccess access, PermissionRepository permissions) {
		this.access = access;
		this.permissions = permissions;
		this.roleRepository = roleRepository;
	}

	@ReadTransaction
	public PageData<RoleRecordDTO> retrieveRoles(RetrieveRoleQuery query) {
		ManagementScope scope = access.current();
		PageData<Role> page = roleRepository.findPage(query.keyword(), query.page(), query.size());
		List<RoleRecordDTO> records = page.records()
				.stream()
				.map(role -> toRecord(role, role.getRoleId().value(), scope))
				.toList();
		return new PageData<>(records, page.page(), page.size(), page.total());
	}

	@ReadTransaction
	public List<RoleRecordDTO> listAllRoles() {
		ManagementScope scope = access.current();
		return roleRepository.findAll()
				.stream()
				.map(role -> toRecord(role, role.getRoleId().value(), scope))
				.toList();
	}

	@ReadTransaction
	public RoleRecordDTO retrieveRole(long roleId) {
		return toRecord(findRole(roleId), roleId, access.current());
	}

	@WriteTransaction(replayable = true)
	public RoleRecordDTO createRole(CreateRoleCommand command) {
		ManagementScope scope = access.write("system:role:create");
		Role role = Role.create(
				RoleId.of(0),
				command.name(),
				RoleEntity.of(command.entity()),
				command.description(),
				Set.of(),
				Set.of(),
				LocalDateTime.now());

		RoleId roleId = roleRepository.save(role);
		AuditFacts.change(roleId.value(), java.util.Map.of(), snapshot(role));
		return toRecord(role, roleId.value(), scope);
	}

	@WriteTransaction(replayable = true)
	public RoleRecordDTO updateRole(long roleId, UpdateRoleCommand command) {
		ManagementScope scope = access.write("system:role:update");
		Role role = managed(roleId, scope);
		var before = snapshot(role);
		role.changeName(command.name());
		role.changeDescription(command.description());

		roleRepository.save(role);
		AuditFacts.change(roleId, before, snapshot(role));
		return toRecord(role, roleId, scope);
	}

	@WriteTransaction(replayable = true)
	public void changeStatus(long roleId, short status) {
		Role role = managed(roleId, access.write("system:role:status"));
		var before = snapshot(role);
		if (status == RoleStatus.ENABLED.getValue()) {
			role.enable();
		} else if (status == RoleStatus.DISABLED.getValue()) {
			role.disable();
		} else {
			throw new BizException(BizCode.BAD_REQUEST, "不支持的角色状态");
		}
		roleRepository.save(role);
		AuditFacts.change(roleId, before, snapshot(role));
	}

	@WriteTransaction(replayable = true)
	public void deleteRole(long roleId) {
		Role role = managed(roleId, access.write("system:role:delete"));
		role.requireRemovable();
		roleRepository.remove(role);
		AuditFacts.change(roleId, snapshot(role), java.util.Map.of());
	}

	@WriteTransaction(replayable = true)
	public void assignPermissions(long roleId, AssignRolePermissionsCommand command) {
		ManagementScope scope = access.write("system:permission:assign");
		Role role = findRole(roleId);
		if (command.permissionIds() == null) throw new IllegalArgumentException("请提供权限集合");
		Set<PermissionId> target = permissionIdsOf(command.permissionIds());
		scope.checkGrants(role, target);
		new PermissionGraph(permissions.findAll()).validate(role, target);
		var before = snapshot(role);
		synchronizePermissions(role, target);
		roleRepository.save(role);
		AuditFacts.change(roleId, before, snapshot(role));
	}

	private Role managed(long id, ManagementScope scope) {
		Role role = findRole(id);
		ManagementScope.require(scope.manages(role), "角色超出管理范围");
		return role;
	}

	private Role findRole(long roleId) {
		return roleRepository.findById(RoleId.of(roleId))
				.orElseThrow(() -> new BizException(BizCode.ROLE_NOT_FOUND, "角色不存在"));
	}

	private void synchronizePermissions(Role role, Set<PermissionId> targetPermissionIds) {
		Set<PermissionId> currentPermissionIds = new HashSet<>(role.getPermissionIds());
		targetPermissionIds.stream()
				.filter(permissionId -> !currentPermissionIds.contains(permissionId))
				.forEach(role::grantPermission);
		currentPermissionIds.stream()
				.filter(permissionId -> !targetPermissionIds.contains(permissionId))
				.forEach(role::revokePermission);
	}

	private RoleRecordDTO toRecord(Role role, long roleId, ManagementScope scope) {
		Set<Long> permissionIds = role.getPermissionIds()
				.stream()
				.map(PermissionId::value)
				.collect(Collectors.toSet());

		return new RoleRecordDTO(
				roleId,
				role.getName(),
				role.getEntity().entity(),
				role.getDescription(),
				role.getStatus().getValue(),
				permissionIds,
				role.isSystemAdmin(),
				scope.manages(role),
				scope.assigns(role),
				role.getCreateTime(),
				role.getUpdateTime());
	}

	private static Set<PermissionId> permissionIdsOf(Set<Long> permissionIds) {
		return permissionIds == null
				? Set.of()
				: permissionIds.stream().map(PermissionId::of).collect(Collectors.toSet());
	}
}
