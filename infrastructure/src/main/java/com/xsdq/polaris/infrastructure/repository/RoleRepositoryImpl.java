package com.xsdq.polaris.infrastructure.repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.model.menu.MenuId;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.mapper.RoleMapper;
import com.xsdq.polaris.infrastructure.mapper.RoleMenuRelationMapper;
import com.xsdq.polaris.infrastructure.mapper.RolePermissionRelationMapper;
import com.xsdq.polaris.infrastructure.persistence.RolePO;
import com.xsdq.polaris.infrastructure.persistence.assembler.RoleAssembler;

import org.springframework.stereotype.Repository;

@Repository
public class RoleRepositoryImpl implements RoleRepository {

    private final RoleMapper roleMapper;
    private final RolePermissionRelationMapper rolePermissionRelationMapper;
    private final RoleMenuRelationMapper roleMenuRelationMapper;

    public RoleRepositoryImpl(RoleMapper roleMapper,
                              RolePermissionRelationMapper rolePermissionRelationMapper,
                              RoleMenuRelationMapper roleMenuRelationMapper) {
        this.roleMapper = roleMapper;
		this.rolePermissionRelationMapper = rolePermissionRelationMapper;
		this.roleMenuRelationMapper = roleMenuRelationMapper;
	}

    @Override
    public Optional<Role> findById(RoleId id) {
        RolePO rolePO = roleMapper.selectById(id.value());
        if (rolePO == null)
            return Optional.empty();

        Set<Long> permissionIds = rolePermissionRelationMapper.selectPermissionIdsByRoleId(id.value());
        Set<Long> menuIds = roleMenuRelationMapper.selectMenuIdsByRoleId(id.value());

        return Optional.of(RoleAssembler.toDomain(rolePO, permissionIds, menuIds));
    }

    @Override
    public List<Role> findAll(TenantId tenantId) {
        List<RolePO> rolePOs = roleMapper.selectByTenantId(tenantId.value());
        return assembleCompleteRole(rolePOs);
    }

    @Override
    public List<Role> findByIds(Collection<RoleId> ids) {
        List<RolePO> rolePOs = roleMapper.selectByIds(
                ids.stream()
                        .map(RoleId::value)
                        .collect(Collectors.toSet())
        );
        return assembleCompleteRole(rolePOs);
    }

    @Override
    public void save(Role role) {
        RolePO rolePO = RoleAssembler.toPO(role);
        roleMapper.insertOrUpdate(rolePO);

        // 使用数据库自增id时, 新建Role对象只有当执行数据库成功(insert/update)时才会分配id,
        // 所以此处建议使用po对象的主键id.
        applyRolePermissionRelations(rolePO.getId(), role.getPermissionIds());
        applyRoleMenuRelations(rolePO.getId(), role.getMenuIds());
    }

    @Override
    public void remove(Role role) {
        doRemovePermissionRelations(role.getRoleId().value());
        doRemoveMenuRelations(role.getRoleId().value());
        roleMapper.deleteById(role.getRoleId().value());
    }

    private void doRemovePermissionRelations(long roleId) {
        rolePermissionRelationMapper.deleteByRoleId(roleId);
    }

    private void doRemoveMenuRelations(long roleId) {
        roleMenuRelationMapper.deleteByRoleId(roleId);
    }

    private void applyRolePermissionRelations(long roleId, Set<PermissionId> permissionIds) {
        doRemovePermissionRelations(roleId);

        if (!permissionIds.isEmpty()) {
            rolePermissionRelationMapper.batchInsertRolePermissionRelations(
                    roleId,
                    permissionIds.stream()
                            .map(PermissionId::value)
                            .collect(Collectors.toSet())
            );
        }
    }

    private void applyRoleMenuRelations(long roleId, Set<MenuId> menuIds) {
        doRemoveMenuRelations(roleId);

        if (!menuIds.isEmpty()) {
            roleMenuRelationMapper.batchInsertRoleMenuRelations(
                    roleId,
                    menuIds.stream()
                            .map(MenuId::value)
                            .collect(Collectors.toSet())
            );
        }
    }

    private List<Role> assembleCompleteRole(List<RolePO> rolePOs) {
        if (rolePOs == null || rolePOs.isEmpty())
            return Collections.emptyList();

        List<Role> roles = new ArrayList<>(rolePOs.size());
        for (RolePO rolePO : rolePOs) {
            Set<Long> permissionIds = rolePermissionRelationMapper.selectPermissionIdsByRoleId(rolePO.getId());
            Set<Long> menuIds = roleMenuRelationMapper.selectMenuIdsByRoleId(rolePO.getId());

            roles.add(RoleAssembler.toDomain(rolePO, permissionIds, menuIds));
        }
        return roles;
    }
}
