package com.xsdq.polaris.application.identity.command.role;

/**
 * 修改角色状态命令.
 *
 * @param status 目标状态(0:禁用 1:启用)
 * @author XiaoYu
 * @since 2026/12/5 22:46
 */
public record ChangeRoleStatusCommand(short status) {
}
