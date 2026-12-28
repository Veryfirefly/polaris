package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleEntity;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.role.RoleStatus;
import com.xsdq.polaris.infrastructure.persistence.RolePO;

import java.util.Set;
import java.util.stream.Collectors;

public class RoleAssembler {

    public static Role toDomain(RolePO rolePO, Set<Long> permissionIds, Set<Long> menuIds) {
        return Role.reconstitute(
                RoleId.of(rolePO.getId()),
                rolePO.getName(),
                RoleEntity.of(rolePO.getEntity()),
                rolePO.getDescription(),
                RoleStatus.of(rolePO.getStatus()),
                permissionIds.stream()
                        .map(PermissionId::of)
                        .collect(Collectors.toSet()),
                menuIds.stream()
                        .map(ResourceId::of)
                        .collect(Collectors.toSet()),
                rolePO.getCreateTime(),
                rolePO.getUpdateTime(), Boolean.TRUE.equals(rolePO.getSystemAdmin()));
    }

    public static RolePO toPO(Role role) {
        RolePO rolePO = new RolePO();
        // 新建角色时 id 为占位值(0), 由数据库自增生成, 不能写入主键.
        if (role.getRoleId().value() > 0) {
            rolePO.setId(role.getRoleId().value());
        }
        // todo 租户上下文接入后回填租户id(本版本不做多租户)
        rolePO.setName(role.getName());
        rolePO.setEntity(role.getEntity().entity());
        rolePO.setDescription(role.getDescription());
        rolePO.setStatus(role.getStatus().getValue());
        rolePO.setCreateTime(role.getCreateTime());
        rolePO.setUpdateTime(role.getUpdateTime());
        return rolePO;
    }
}
