package com.xsdq.polaris.console.controller.system;

import java.util.List;

import com.xsdq.polaris.application.dto.PermissionDTO;
import com.xsdq.polaris.application.service.PermissionAppService;
import com.xsdq.polaris.common.response.Response;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统管理 - 权限定义查询接口(供角色权限分配选择).
 *
 * @author XiaoYu
 * @since 2026/12/5 22:44
 */
@RestController
@RequestMapping("/api/system/permissions")
public class SystemPermissionController {

	private final PermissionAppService permissionAppService;

	public SystemPermissionController(PermissionAppService permissionAppService) {
		this.permissionAppService = permissionAppService;
	}

	@GetMapping
	public Response<List<PermissionDTO>> listPermissions() {
		return Response.ok(permissionAppService.listAllPermissions());
	}
}
