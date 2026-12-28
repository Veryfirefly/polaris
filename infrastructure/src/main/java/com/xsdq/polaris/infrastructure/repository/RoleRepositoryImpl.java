package com.xsdq.polaris.infrastructure.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.mapper.RoleMapper;
import com.xsdq.polaris.infrastructure.mapper.RolePermissionRelationMapper;
import com.xsdq.polaris.infrastructure.mapper.UserRoleRelationMapper;
import com.xsdq.polaris.infrastructure.persistence.RolePO;
import com.xsdq.polaris.infrastructure.persistence.assembler.RoleAssembler;
import com.xsdq.polaris.infrastructure.repository.support.RelationSynchronizer;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class RoleRepositoryImpl implements RoleRepository {

    private final RoleMapper roleMapper;
    private final RelationSynchronizer rolePermissions;
    private final UserRoleRelationMapper userRoles;
    private final OperatorContext operator;

    public RoleRepositoryImpl(RoleMapper roleMapper, RolePermissionRelationMapper rolePermissions,
                              UserRoleRelationMapper userRoles, OperatorContext operator) {
        this.roleMapper = roleMapper;
        this.rolePermissions = new RelationSynchronizer(rolePermissions);
        this.userRoles = userRoles;
        this.operator = operator;
    }

    @Override
    public Optional<Role> findById(RoleId id) {
        RolePO rolePO = roleMapper.selectById(id.value());
        if (rolePO == null)
            return Optional.empty();

        return assembleCompleteRole(List.of(rolePO)).stream().findFirst();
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
        if (ids.isEmpty()) return List.of();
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
        rolePermissions.sync(rolePO.getId(), role.getPermissionIds().stream()
                .map(PermissionId::value).collect(Collectors.toSet()), operator.currentId().value());
        return RoleId.of(rolePO.getId());
    }

    @Override
    public void remove(Role role) {
        role.requireRemovable();
        long id = role.getRoleId().value();
        long actorId = operator.currentId().value();
        rolePermissions.sync(id, Set.of(), actorId);
        userRoles.archiveByRoleId(id, actorId);
        roleMapper.archiveById(id, actorId);
    }

    private List<Role> assembleCompleteRole(List<RolePO> records) {
        var granted = rolePermissions.load(records.stream().map(RolePO::getId).toList());
        return records.stream().map(po -> RoleAssembler.toDomain(po,
                granted.getOrDefault(po.getId(), Set.of()), Set.of())).toList();
    }
}
