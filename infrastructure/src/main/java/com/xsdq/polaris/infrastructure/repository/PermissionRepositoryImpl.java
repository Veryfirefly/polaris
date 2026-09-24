package com.xsdq.polaris.infrastructure.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.PermissionCode;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.repository.PermissionRepository;
import com.xsdq.polaris.infrastructure.mapper.PermissionMapper;
import com.xsdq.polaris.infrastructure.persistence.PermissionPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.PermissionAssembler;

import org.springframework.stereotype.Repository;

@Repository
public class PermissionRepositoryImpl implements PermissionRepository {

    private final PermissionMapper permissionMapper;

    public PermissionRepositoryImpl(PermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    @Override
    public Optional<Permission> findById(PermissionId id) {
        PermissionPO permissionPO = permissionMapper.selectById(id.value());
        if (permissionPO == null)
            return Optional.empty();

        return Optional.of(PermissionAssembler.toDomain(permissionPO));
    }

    @Override
    public Optional<Permission> findByCode(PermissionCode code) {
        PermissionPO permissionPO = permissionMapper.selectByCode(code.code());
        if (permissionPO == null)
            return Optional.empty();

        return Optional.of(PermissionAssembler.toDomain(permissionPO));
    }

    @Override
    public List<Permission> findByIds(Collection<PermissionId> ids) {
        return permissionMapper.selectByIds(
                    ids.stream()
                            .map(PermissionId::value)
                            .collect(Collectors.toSet()))
                .stream()
                .map(PermissionAssembler::toDomain)
                .toList();
    }

    @Override
    public List<Permission> findAll() {
        return permissionMapper.selectList(null)
                .stream()
                .map(PermissionAssembler::toDomain)
                .toList();
    }

    @Override
    public void save(Permission permission) {
        PermissionPO permissionPO = PermissionAssembler.toPO(permission);
        permissionMapper.insertOrUpdate(permissionPO);
    }

    @Override
    public void remove(Permission permission) {
        permissionMapper.deleteById(permission.getId().value());
    }
}
