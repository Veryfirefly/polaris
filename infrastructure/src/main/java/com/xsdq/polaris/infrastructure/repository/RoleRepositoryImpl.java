package com.xsdq.polaris.infrastructure.repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.model.resource.ResourceId;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.mapper.RoleMapper;
import com.xsdq.polaris.infrastructure.mapper.RoleMenuRelationMapper;
import com.xsdq.polaris.infrastructure.mapper.RolePermissionRelationMapper;
import com.xsdq.polaris.infrastructure.mapper.UserRoleRelationMapper;
import com.xsdq.polaris.infrastructure.persistence.RolePO;
import com.xsdq.polaris.infrastructure.persistence.assembler.RoleAssembler;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class RoleRepositoryImpl implements RoleRepository {

    private final RoleMapper roleMapper;
    private final RolePermissionRelationMapper rolePermissionRelationMapper;
    private final RoleMenuRelationMapper roleMenuRelationMapper;
    private final UserRoleRelationMapper userRoleRelationMapper;

    public RoleRepositoryImpl(RoleMapper roleMapper,
                              RolePermissionRelationMapper rolePermissionRelationMapper,
                              RoleMenuRelationMapper roleMenuRelationMapper,
                              UserRoleRelationMapper userRoleRelationMapper) {
        this.roleMapper = roleMapper;
		this.rolePermissionRelationMapper = rolePermissionRelationMapper;
		this.roleMenuRelationMapper = roleMenuRelationMapper;
		this.userRoleRelationMapper = userRoleRelationMapper;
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
    public PageData<Role> findPage(String keyword, int page, int size) {
        LambdaQueryWrapper<RolePO> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(condition -> condition.like(RolePO::getName, keyword)
                .or()
                .like(RolePO::getEntity, keyword));
        }
        wrapper.orderByAsc(RolePO::getId);

        Page<RolePO> result = roleMapper.selectPage(new Page<>(page, size), wrapper);
        List<Role> roles = assembleCompleteRole(result.getRecords());
        return new PageData<>(roles, page, size, result.getTotal());
    }

    @Override
    public List<Role> findAll() {
        return assembleCompleteRole(roleMapper.selectList(null));
    }

    @Override
    public List<Role> findAll(TenantId tenantId) {
        throw new UnsupportedOperationException("Not supported yet.");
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
    public RoleId save(Role role) {
        RolePO rolePO = RoleAssembler.toPO(role);
        try {
            roleMapper.insertOrUpdate(rolePO);
        } catch (DuplicateKeyException exception) {
            // 角色标识唯一性由数据库唯一索引保证, 并发场景下以约束为准.
            throw new BizException(BizCode.ROLE_ENTITY_EXISTS, "角色标识已存在");
        }

        // 使用数据库自增id时, 新建Role对象只有当执行数据库成功(insert/update)时才会分配id,
        // 所以此处建议使用po对象的主键id.
        applyRolePermissionRelations(rolePO.getId(), role.getPermissionIds());
        applyRoleMenuRelations(rolePO.getId(), role.getMenuIds());
        return RoleId.of(rolePO.getId());
    }

    @Override
    public void remove(Role role) {
        long roleId = role.getRoleId().value();
        doRemovePermissionRelations(roleId);
        doRemoveMenuRelations(roleId);
        // 清理用户-角色关联, 避免删除角色后留下孤儿关系.
        userRoleRelationMapper.deleteByRoleId(roleId);
        roleMapper.deleteById(roleId);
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

    private void applyRoleMenuRelations(long roleId, Set<ResourceId> resourceIds) {
        doRemoveMenuRelations(roleId);

        if (!resourceIds.isEmpty()) {
            roleMenuRelationMapper.batchInsertRoleMenuRelations(
                    roleId,
                    resourceIds.stream()
                            .map(ResourceId::value)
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
