package com.xsdq.polaris.infrastructure.repository.decorator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.xsdq.polaris.common.response.PageData;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.role.RoleId;
import com.xsdq.polaris.domain.identity.model.tenant.TenantId;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;
import com.xsdq.polaris.infrastructure.cache.RoleCache;
import com.xsdq.polaris.infrastructure.transaction.CleanupOutbox;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Cache-aside装饰器: 在{@link RoleRepository}查询路径上为角色增加缓存.
 *
 * <p>事务内直接读取数据库。保存、删除和清理任务同事务提交，提交后异步失效缓存。
 *
 * @author XiaoYu
 * @since 2026/12/2 22:52
 */
@Repository
@Primary
public class CachingRoleRepository implements RoleRepository {

	private final RoleRepository delegate;
	private final RoleCache roleCache;
	private final CleanupOutbox outbox;

	public CachingRoleRepository(
			@Qualifier("roleRepositoryImpl") RoleRepository delegate,
			RoleCache roleCache,
			CleanupOutbox outbox) {
		this.outbox = outbox;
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
	@Transactional(propagation = Propagation.MANDATORY)
	public RoleId save(Role role) {
		RoleId roleId = delegate.save(role);
		outbox.role(roleId.value());
		return roleId;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void remove(Role role) {
		delegate.remove(role);
		outbox.role(role.getRoleId().value());
	}

	private Role cache(Role role) {
		roleCache.put(role);
		return role;
	}
}
