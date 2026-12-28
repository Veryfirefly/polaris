package com.xsdq.polaris.console.controller.system;

import com.xsdq.polaris.console.audit.AuditOperation;

import com.xsdq.polaris.application.identity.command.user.ChangeUserStatusCommand;
import com.xsdq.polaris.application.identity.command.user.CreateUserCommand;
import com.xsdq.polaris.application.identity.command.user.UpdateUserCommand;
import com.xsdq.polaris.application.identity.dto.user.UserRecordDTO;
import com.xsdq.polaris.application.identity.query.RetrieveUserQuery;
import com.xsdq.polaris.application.identity.service.UserAppService;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageResponse;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.domain.identity.model.user.UserStatus;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;

import org.springframework.security.core.Authentication;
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
 * 系统管理 - 用户管理接口.
 *
 * @author XiaoYu
 * @since 2026/12/5 22:40
 */
@RestController
@RequestMapping("/api/system/users")
public class SystemUserController {

	private final UserAppService userAppService;

	public SystemUserController(UserAppService userAppService) {
		this.userAppService = userAppService;
	}

	@GetMapping
	public PageResponse<UserRecordDTO> retrieveUsers(
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) Short status) {
		return PageResponse.of(
				userAppService.retrieveUsers(new RetrieveUserQuery(page, size, keyword, status)));
	}

	@GetMapping("/{userId}")
	public Response<UserRecordDTO> retrieveUser(@PathVariable long userId) {
		return Response.ok(userAppService.retrieveUser(userId));
	}

	@AuditOperation(mask = {"contact", "email", "address"})
	@PostMapping
	public Response<UserRecordDTO> createUser(@RequestBody CreateUserCommand command) {
		return Response.ok(userAppService.createUser(command));
	}

	@AuditOperation(mask = {"contact", "email", "address"})
	@PutMapping("/{userId}")
	public Response<UserRecordDTO> updateUser(
			@PathVariable long userId, @RequestBody UpdateUserCommand command) {
		return Response.ok(userAppService.updateUser(userId, command));
	}

	@AuditOperation
	@PutMapping("/{userId}/status")
	public Response<Void> changeUserStatus(
			@PathVariable long userId,
			@RequestBody ChangeUserStatusCommand command,
			Authentication authentication) {
		// 防呆: 不允许冻结当前登录用户, 避免把自己锁在系统外.
		PolarisUserDetails currentUser = (PolarisUserDetails) authentication.getPrincipal();
		if (command.status() == UserStatus.FROZEN.getStatus()
				&& currentUser.getId() != null
				&& currentUser.getId() == userId) {
			throw new BizException(BizCode.BAD_REQUEST, "不能冻结当前登录用户");
		}
		userAppService.changeStatus(userId, command);
		return Response.ok();
	}

	@AuditOperation
	@DeleteMapping("/{userId}")
	public Response<Void> deleteUser(@PathVariable long userId, Authentication authentication) {
		// 防呆: 不允许删除当前登录用户.
		PolarisUserDetails currentUser = (PolarisUserDetails) authentication.getPrincipal();
		if (currentUser.getId() != null && currentUser.getId() == userId) {
			throw new BizException(BizCode.BAD_REQUEST, "不能删除当前登录用户");
		}
		userAppService.deleteUser(userId);
		return Response.ok();
	}
}
