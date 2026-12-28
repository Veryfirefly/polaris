package com.xsdq.polaris.infrastructure.persistence.assembler;

import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.user.Account;
import com.xsdq.polaris.domain.identity.model.user.Email;
import com.xsdq.polaris.domain.identity.model.user.Password;
import com.xsdq.polaris.domain.identity.model.user.User;
import com.xsdq.polaris.domain.identity.model.user.UserId;
import com.xsdq.polaris.domain.identity.model.user.UserStatus;
import com.xsdq.polaris.infrastructure.persistence.UserPO;

/**
 *
 * @author XiaoYu
 * @since 2026/8/28 17:49
 */
public final class UserAssembler {

	public static User toDomain(UserPO userPO, Set<Long> roleIds) {
		return User.reconstitute(
				UserId.of(userPO.getId()),
				userPO.getNickname(),
				Account.of(userPO.getAccount()),
				Password.of(userPO.getPassword()),
				userPO.getEmail() == null ? null : Email.of(userPO.getEmail()),
				userPO.getPhone(),
				userPO.getAddress(),
				userPO.getAvatarPath(),
				UserStatus.of(userPO.getStatus()),
				roleIds.stream().map(RoleId::of).collect(Collectors.toSet()),
				userPO.getCreateTime(),
				userPO.getUpdateTime(),
				userPO.getSessionVersion());
	}

	public static UserPO toPO(User user) {
		UserPO userPO = new UserPO();
		// 新建用户时 id 为占位值(0), 由数据库自增生成, 不能写入主键.
		if (user.getUserId().value() > 0) {
			userPO.setId(user.getUserId().value());
		}
		userPO.setNickname(user.getNickname());
		userPO.setAccount(user.getAccount().value());
		userPO.setPassword(user.getPassword().encodedValue());
		userPO.setEmail(user.getEmail() == null ? null : user.getEmail().address());
		userPO.setPhone(user.getContact());
		userPO.setAddress(user.getAddress());
		userPO.setAvatarPath(user.getAvatar());
		userPO.setStatus(user.getStatus().getStatus());
		userPO.setCreateTime(user.getCreateTime());
		userPO.setUpdateTime(user.getUpdateTime());
		return userPO;
	}
}
