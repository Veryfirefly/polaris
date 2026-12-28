package com.xsdq.polaris.application.identity.command.user;

import java.util.Set;

/**
 * 新建用户命令.
 *
 * @param account 登录账号
 * @param password 原始密码
 * @param nickname 昵称
 * @param email 邮箱(可空)
 * @param contact 联系方式(可空)
 * @param address 联系地址(可空)
 * @param roleIds 角色id集合
 * @author XiaoYu
 * @since 2026/12/5 22:16
 */
public record CreateUserCommand(
		String account,
		String password,
		String nickname,
		String email,
		String contact,
		String address,
		Set<Long> roleIds) {
}
