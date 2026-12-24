package com.xsdq.polaris.infrastructure.repository.cache;

import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.model.role.Role;
import com.xsdq.polaris.domain.model.role.RoleId;
import com.xsdq.polaris.domain.model.tenant.TenantId;
import com.xsdq.polaris.domain.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.cache.RoleCache;
import com.xsdq.polaris.infrastructure.repository.RoleRepositoryImpl;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

/**
 * Cache-aside装饰器: 在{@link RoleRepository}查询路径上为角色增加缓存.
 *
 * <p>角色与权限的授权关系(role_permission_relations)变更后, 角色实体随之失效,
 * 使下一次权限解析立即读到最新授权, 实现权限变更的零延迟生效.
 *
 * @author XiaoYu
 * @since 2026/12/2 22:52
 */
@Repository
@Primary
public class CachingRoleRepository implements RoleRepository {

	private final RoleRepositoryImpl delegate;
	private final RoleCache roleCache;

	public CachingRoleRepository(RoleRepositoryImpl delegate, RoleCache roleCache) {
		this.delegate = delegate;
		this.roleCache = roleCache;
	}

	@Override
	public Optional<Role> findById(RoleId id) {
		if (TransactionSynchronizationManager.isActualTransactionActive()) return delegate.findById(id);
		Optional<Role> cached = roleCache.find(id.value());
		if (cached.isPresent()) {
			return cached;
		}

		Optional<Role> loaded = delegate.findById(id);
		loaded.ifPresent(this::cache);
		return loaded;
	}

	@Override
	public PageData<Role> findPage(String keyword, int page, int size) {
		return delegate.findPage(keyword, page, size);
	}

	@Override
	public List<Role> findAll() {
		return delegate.findAll();
	}

	@Override
	public List<Role> findAll(TenantId tenantId) {
		return delegate.findAll(tenantId);
	}

	@Override
	public List<Role> findByIds(Collection<RoleId> ids) {
		if (TransactionSynchronizationManager.isActualTransactionActive()) return delegate.findByIds(ids);
		List<Long> idValues = ids.stream()
				.map(RoleId::value)
				.toList();

		Map<Long, Role> cached = roleCache.findCached(idValues);
		if (cached.size() == idValues.size()) {
			return List.copyOf(cached.values());
		}

		List<RoleId> missedIds = ids.stream()
				.filter(id -> !cached.containsKey(id.value()))
				.toList();

		List<Role> roles = new ArrayList<>(idValues.size());
		roles.addAll(cached.values());
		for (Role role : delegate.findByIds(missedIds)) {
			roles.add(cache(role));
		}
		return roles;
	}

	@Override
	public RoleId save(Role role) {
		RoleId roleId = delegate.save(role);
		AfterCommit.run(() -> roleCache.evict(roleId.value()));
		return roleId;
	}

	@Override
	public void remove(Role role) {
		delegate.remove(role);
		AfterCommit.run(() -> roleCache.evict(role.getRoleId().value()));
	}

	private Role cache(Role role) {
		roleCache.put(role);
		return role;
	}
}
