package com.xsdq.polaris.application.identity.assembler;

import com.xsdq.polaris.application.identity.dto.role.RoleDTO;
import com.xsdq.polaris.application.identity.dto.user.UserDTO;
import com.xsdq.polaris.application.identity.dto.user.UserRecordDTO;
import com.xsdq.polaris.application.identity.policy.LoginRestriction;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.user.User;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class UserAssembler {
    private UserAssembler() {}

    public static UserDTO toAuthDTO(User user, Set<RoleDTO> roles, LoginRestriction restriction) {
        return new UserDTO(
                user.getUserId().value(),
                user.getSessionVersion(),
                user.getAccount().value(),
                user.getPassword().encodedValue(),
                user.getNickname(),
                // 邮箱允许为空(管理端创建用户时可不填), 认证流程不能因此失败.
                user.getEmail() == null ? null : user.getEmail().address(),
                user.getContact(),
                user.getAddress(),
                user.getAvatar(),
                user.getStatus().getStatus(),
                roles,
                restriction,
                user.getCreateTime(),
                user.getUpdateTime());
    }

    public static UserRecordDTO toRecordDTO(
            User user, long userId, Map<RoleId, Role> roles, boolean manageable) {
        Set<Long> roleIds =
                user.getRoleIds().stream().map(RoleId::value).collect(Collectors.toSet());
        Set<String> roleNames =
                user.getRoleIds().stream()
                        .map(roles::get)
                        .filter(Objects::nonNull)
                        .map(Role::getName)
                        .collect(Collectors.toSet());

        return new UserRecordDTO(
                userId,
                user.getAccount().value(),
                user.getNickname(),
                user.getEmail() == null ? null : user.getEmail().address(),
                user.getContact(),
                user.getAddress(),
                user.getAvatar(),
                user.getStatus().getStatus(),
                roleIds,
                roleNames,
                manageable,
                user.getCreateTime(),
                user.getUpdateTime());
    }
}
