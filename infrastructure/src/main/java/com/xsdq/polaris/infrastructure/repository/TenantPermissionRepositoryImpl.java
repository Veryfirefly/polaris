package com.xsdq.polaris.infrastructure.repository;

import java.util.List;
import java.util.Optional;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantPermission;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.repository.TenantPermissionRepository;
import com.xsdq.polaris.infrastructure.mapper.TenantPermissionMapper;
import com.xsdq.polaris.infrastructure.persistence.TenantPermissionPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.TenantPermissionAssembler;

import org.springframework.stereotype.Repository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/7 15:12
 */
@Repository
public class TenantPermissionRepositoryImpl implements TenantPermissionRepository {

	private final TenantPermissionMapper tenantPermissionMapper;

	public TenantPermissionRepositoryImpl(TenantPermissionMapper tenantPermissionMapper) {
		this.tenantPermissionMapper = tenantPermissionMapper;
	}

	@Override
	public Optional<TenantPermission> findById(TenantId tenantId, PermissionId permissionId) {
		TenantPermissionPO tenantPermissionPO = tenantPermissionMapper.selectByPrimaryKey(
				tenantId.value(), permissionId.value());
		if (tenantPermissionPO == null)
			return Optional.empty();

		return Optional.of(TenantPermissionAssembler.toDomain(tenantPermissionPO));
	}

	@Override
	public List<TenantPermission> findAllByTenantId(TenantId tenantId) {
		return tenantPermissionMapper.selectListByTenantId(tenantId.value())
				.stream()
				.map(TenantPermissionAssembler::toDomain)
				.toList();
	}

	@Override
	public void save(TenantPermission tenantPermission) {
		TenantPermissionPO tenantPermissionPO = TenantPermissionAssembler.toPO(tenantPermission);
		tenantPermissionMapper.insertOrUpdate(tenantPermissionPO);
	}

	@Override
	public void remove(TenantPermission tenantPermission) {
		tenantPermissionMapper.delete(
				new LambdaQueryChainWrapper<>(TenantPermissionPO.class)
						.eq(TenantPermissionPO::getTenantId, tenantPermission.getTenantId().value())
						.eq(TenantPermissionPO::getPermissionId, tenantPermission.getPermissionId().value())
		);
	}
}
