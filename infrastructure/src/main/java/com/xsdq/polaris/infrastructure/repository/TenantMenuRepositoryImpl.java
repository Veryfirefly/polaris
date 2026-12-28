package com.xsdq.polaris.infrastructure.repository;

import java.util.List;
import java.util.Optional;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantMenu;
import com.xsdq.polaris.domain.identity.repository.TenantMenuRepository;
import com.xsdq.polaris.infrastructure.mapper.TenantMenuMapper;
import com.xsdq.polaris.infrastructure.persistence.TenantMenuPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.TenantMenuAssembler;

import org.springframework.stereotype.Repository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/9 17:28
 */
@Repository
public class TenantMenuRepositoryImpl implements TenantMenuRepository {

	private final TenantMenuMapper tenantMenuMapper;

	public TenantMenuRepositoryImpl(TenantMenuMapper tenantMenuMapper) {
		this.tenantMenuMapper = tenantMenuMapper;
	}

	@Override
	public Optional<TenantMenu> findById(TenantId tenantId, ResourceId resourceId) {
		TenantMenuPO tenantMenuPO = tenantMenuMapper.selectByPrimaryKey(tenantId.value(), resourceId.value());
		if (tenantMenuPO == null)
			return Optional.empty();

		return Optional.of(TenantMenuAssembler.toDomain(tenantMenuPO));
	}

	@Override
	public List<TenantMenu> findAllByTenantId(TenantId tenantId) {
		return tenantMenuMapper.selectListByTenantId(tenantId.value())
				.stream()
				.map(TenantMenuAssembler::toDomain)
				.toList();
	}

	@Override
	public void save(TenantMenu tenantMenu) {
		TenantMenuPO tenantMenuPO = TenantMenuAssembler.toPO(tenantMenu);
		tenantMenuMapper.insertOrUpdate(tenantMenuPO);
	}

	@Override
	public void remove(TenantMenu tenantMenu) {
		tenantMenuMapper.delete(
				new LambdaQueryChainWrapper<>(TenantMenuPO.class)
						.eq(TenantMenuPO::getTenantId, tenantMenu.getTenantId().value())
						.eq(TenantMenuPO::getMenuId, tenantMenu.getMenuId().value())
		);
	}
}
