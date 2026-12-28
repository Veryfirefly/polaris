package com.xsdq.polaris.domain.identity.repository;

import com.xsdq.polaris.common.annotation.LaterSupported;
import com.xsdq.polaris.domain.identity.model.tenant.Tenant;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;

import java.util.List;
import java.util.Optional;

/**
 * @author XiaoYu
 * @since 2026/8/12 16:52
 */
@LaterSupported
public interface TenantRepository {

  Optional<Tenant> findById(TenantId id);

  List<Tenant> findAll();

  void save(Tenant tenant);

  void remove(Tenant tenant);
}
