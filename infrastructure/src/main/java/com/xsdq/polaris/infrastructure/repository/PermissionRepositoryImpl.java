package com.xsdq.polaris.infrastructure.repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.infrastructure.mapper.PermissionDependencyMapper;
import com.xsdq.polaris.infrastructure.mapper.PermissionMapper;
import com.xsdq.polaris.infrastructure.persistence.PermissionPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.PermissionAssembler;
import com.xsdq.polaris.infrastructure.repository.support.RelationSynchronizer;

import org.springframework.stereotype.Repository;

@Repository
public class PermissionRepositoryImpl implements PermissionRepository {

    private final PermissionMapper permissionMapper;

    private final RelationSynchronizer dependencies;
    private final OperatorContext operator;

    public PermissionRepositoryImpl(PermissionMapper permissionMapper, PermissionDependencyMapper dependencies,
                                    OperatorContext operator) {
        this.permissionMapper = permissionMapper;
        this.dependencies = new RelationSynchronizer(dependencies);
        this.operator = operator;
    }

    @Override
    public Optional<Permission> findById(PermissionId id) {
        PermissionPO permissionPO = permissionMapper.selectById(id.value());
        if (permissionPO == null)
            return Optional.empty();

        return assemble(List.of(permissionPO)).stream().findFirst();
    }

    @Override
    public Optional<Permission> findByCode(PermissionEntity code) {
        PermissionPO permissionPO = permissionMapper.selectByCode(code.entity());
        if (permissionPO == null)
            return Optional.empty();

        return assemble(List.of(permissionPO)).stream().findFirst();
    }

    @Override
    public List<Permission> findByIds(Collection<PermissionId> ids) {
        if (ids.isEmpty()) return List.of();
        return assemble(permissionMapper.selectByIds(ids.stream().map(PermissionId::value).toList()));
    }

    @Override
    public List<Permission> findAll() {
        return assemble(permissionMapper.selectList(null));
    }

    private List<Permission> assemble(List<PermissionPO> records) {
        var links = dependencies.load(records.stream().map(PermissionPO::getId).toList());
        return records.stream().map(po -> PermissionAssembler.toDomain(po,
                links.getOrDefault(po.getId(), Set.of()))).toList();
    }

    @Override
    public PermissionId save(Permission permission) {
        PermissionPO po = PermissionAssembler.toPO(permission);
        permissionMapper.insertOrUpdate(po);
        dependencies.sync(po.getId(), permission.dependencies().stream()
                .map(PermissionId::value).collect(Collectors.toSet()), operator.currentId().value());
        return PermissionId.of(po.getId());
    }

    @Override
    public void remove(Permission permission) {
        permissionMapper.archiveById(permission.getId().value(), operator.currentId().value());
    }
}
