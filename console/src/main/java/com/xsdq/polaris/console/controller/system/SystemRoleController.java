package com.xsdq.polaris.console.controller.system;

import com.xsdq.polaris.console.audit.AuditOperation;

import java.util.List;

import com.xsdq.polaris.application.identity.command.role.AssignRolePermissionsCommand;
import com.xsdq.polaris.application.identity.command.role.ChangeRoleStatusCommand;
import com.xsdq.polaris.application.identity.command.role.CreateRoleCommand;
import com.xsdq.polaris.application.identity.command.role.UpdateRoleCommand;
import com.xsdq.polaris.application.identity.dto.role.RoleRecordDTO;
import com.xsdq.polaris.application.identity.query.RetrieveRoleQuery;
import com.xsdq.polaris.application.identity.service.RoleAppService;
import com.xsdq.polaris.common.response.PageResponse;
import com.xsdq.polaris.common.response.Response;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统管理 - 角色管理接口(含角色权限分配).
 *
 * @author XiaoYu
 * @since 2026/12/5 22:42
 */
@RestController
@RequestMapping("/api/system/roles")
public class SystemRoleController {

	private final RoleAppService roleAppService;

	public SystemRoleController(RoleAppService roleAppService) {
		this.roleAppService = roleAppService;
	}

	@GetMapping
	public PageResponse<RoleRecordDTO> retrieveRoles(
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String keyword) {
		return PageResponse.of(roleAppService.retrieveRoles(new RetrieveRoleQuery(page, size, keyword)));
	}

	@GetMapping("/all")
	public Response<List<RoleRecordDTO>> listAllRoles() {
		return Response.ok(roleAppService.listAllRoles());
	}

	@GetMapping("/{roleId}")
	public Response<RoleRecordDTO> retrieveRole(@PathVariable long roleId) {
		return Response.ok(roleAppService.retrieveRole(roleId));
	}

	@AuditOperation
	@PostMapping
	public Response<RoleRecordDTO> createRole(@RequestBody CreateRoleCommand command) {
		return Response.ok(roleAppService.createRole(command));
	}

	@AuditOperation
	@PutMapping("/{roleId}")
	public Response<RoleRecordDTO> updateRole(
			@PathVariable long roleId, @RequestBody UpdateRoleCommand command) {
		return Response.ok(roleAppService.updateRole(roleId, command));
	}

	@AuditOperation
	@PutMapping("/{roleId}/status")
	public Response<Void> changeRoleStatus(
			@PathVariable long roleId, @RequestBody ChangeRoleStatusCommand command) {
		roleAppService.changeStatus(roleId, command.status());
		return Response.ok();
	}

	@AuditOperation
	@DeleteMapping("/{roleId}")
	public Response<Void> deleteRole(@PathVariable long roleId) {
		roleAppService.deleteRole(roleId);
		return Response.ok();
	}

	@AuditOperation
	@PutMapping("/{roleId}/permissions")
	public Response<Void> assignPermissions(
			@PathVariable long roleId, @RequestBody AssignRolePermissionsCommand command) {
		roleAppService.assignPermissions(roleId, command);
		return Response.ok();
	}
}
