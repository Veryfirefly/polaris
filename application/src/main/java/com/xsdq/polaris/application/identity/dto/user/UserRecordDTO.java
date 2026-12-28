package com.xsdq.polaris.application.identity.dto.user;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 用户管理读模型: 供系统管理端的用户列表与详情使用(不含密码).
 *
 * @param userId 用户id
 * @param account 登录账号
 * @param nickname 昵称
 * @param email 邮箱
 * @param contact 联系方式
 * @param address 联系地址
 * @param avatar 头像
 * @param status 状态(0:冻结 1:正常 2:未激活)
 * @param roleIds 角色id集合
 * @param roleNames 角色名称集合
 * @param createTime 创建时间
 * @param updateTime 更新时间
 * @author XiaoYu
 * @since 2026/12/5 22:12
 */
public record UserRecordDTO(
		long userId,
		String account,
		String nickname,
		String email,
		String contact,
		String address,
		String avatar,
		short status,
		Set<Long> roleIds,
		Set<String> roleNames,
		boolean manageable,
		LocalDateTime createTime,
		LocalDateTime updateTime) {
}
