package com.xsdq.polaris.application.identity.command.user;

/**
 * 修改用户状态命令.
 *
 * @param status 目标状态(0:冻结 1:正常)
 * @author XiaoYu
 * @since 2026/12/5 22:18
 */
public record ChangeUserStatusCommand(short status) {
}
