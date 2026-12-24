package com.xsdq.polaris.infrastructure.repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import static com.xsdq.polaris.infrastructure.repository.RelationHistory.Relation.DEPENDENCY;
import java.util.Optional;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.PermissionEntity;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.repository.PermissionRepository;
import com.xsdq.polaris.infrastructure.mapper.PermissionMapper;
import com.xsdq.polaris.infrastructure.persistence.PermissionPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.PermissionAssembler;

import org.springframework.stereotype.Repository;

@Repository
public class PermissionRepositoryImpl implements PermissionRepository {

    private final PermissionMapper permissionMapper;

    private final RelationHistory history;

    public PermissionRepositoryImpl(PermissionMapper permissionMapper, RelationHistory history) {
        this.history = history;
        this.permissionMapper = permissionMapper;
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
        var links = history.load(DEPENDENCY, records.stream().map(PermissionPO::getId).toList());
        return records.stream().map(po -> PermissionAssembler.toDomain(po,
                links.getOrDefault(po.getId(), Set.of()))).toList();
    }

    @Override
    public PermissionId save(Permission permission) {
        PermissionPO po = PermissionAssembler.toPO(permission);
        permissionMapper.insertOrUpdate(po);
        history.sync(DEPENDENCY, po.getId(), permission.dependencies().stream()
                .map(PermissionId::value).collect(Collectors.toSet()));
        return PermissionId.of(po.getId());
    }

    @Override
    public void remove(Permission permission) {
        history.archive(permissionMapper, permission.getId().value());
    }
}
