package com.xsdq.polaris.application.service;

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

import org.springframework.transaction.annotation.Transactional;

/**
 * 角色管理的应用服务: 角色列表、创建、修改、状态切换、删除与权限分配.
 *
 * @author XiaoYu
 * @since 2026/12/5 22:30
 */
public class RoleAppService {

	private final RoleRepository roleRepository;

	public RoleAppService(RoleRepository roleRepository) {
		this.roleRepository = roleRepository;
	}

	@Transactional(readOnly = true)
	public PageData<RoleRecordDTO> retrieveRoles(RetrieveRoleQuery query) {
		PageData<Role> page = roleRepository.findPage(query.keyword(), query.page(), query.size());
		List<RoleRecordDTO> records = page.records()
				.stream()
				.map(role -> toRecord(role, role.getRoleId().value()))
				.toList();
		return new PageData<>(records, page.page(), page.size(), page.total());
	}

	@Transactional(readOnly = true)
	public List<RoleRecordDTO> listAllRoles() {
		return roleRepository.findAll()
				.stream()
				.map(role -> toRecord(role, role.getRoleId().value()))
				.toList();
	}

	@Transactional(readOnly = true)
	public RoleRecordDTO retrieveRole(long roleId) {
		return toRecord(findRole(roleId), roleId);
	}

	@Transactional
	public RoleRecordDTO createRole(CreateRoleCommand command) {
		// 角色标识唯一性由数据库唯一索引保证.
		Role role = Role.create(
				RoleId.of(0),
				command.name(),
				RoleEntity.of(command.entity()),
				command.description(),
				permissionIdsOf(command.permissionIds()),
				Set.of(),
				LocalDateTime.now());

		RoleId roleId = roleRepository.save(role);
		return toRecord(role, roleId.value());
	}

	@Transactional
	public RoleRecordDTO updateRole(long roleId, UpdateRoleCommand command) {
		Role role = findRole(roleId);
		role.changeName(command.name());
		role.changeDescription(command.description());
		synchronizePermissions(role, permissionIdsOf(command.permissionIds()));

		roleRepository.save(role);
		return toRecord(role, roleId);
	}

	@Transactional
	public void changeStatus(long roleId, short status) {
		Role role = findRole(roleId);
		if (status == RoleStatus.ENABLED.getValue()) {
			role.enable();
		} else if (status == RoleStatus.DISABLED.getValue()) {
			role.disable();
		} else {
			throw new BizException(BizCode.BAD_REQUEST, "不支持的角色状态");
		}
		roleRepository.save(role);
	}

	@Transactional
	public void deleteRole(long roleId) {
		roleRepository.remove(findRole(roleId));
	}

	@Transactional
	public void assignPermissions(long roleId, AssignRolePermissionsCommand command) {
		Role role = findRole(roleId);
		synchronizePermissions(role, permissionIdsOf(command.permissionIds()));
		roleRepository.save(role);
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

	private RoleRecordDTO toRecord(Role role, long roleId) {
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
				role.getCreateTime(),
				role.getUpdateTime());
	}

	private static Set<PermissionId> permissionIdsOf(Set<Long> permissionIds) {
		return permissionIds == null
				? Set.of()
				: permissionIds.stream().map(PermissionId::of).collect(Collectors.toSet());
	}
}
