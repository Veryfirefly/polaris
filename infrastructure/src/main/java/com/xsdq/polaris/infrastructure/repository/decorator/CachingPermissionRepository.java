package com.xsdq.polaris.infrastructure.repository.decorator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.permission.PermissionEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.infrastructure.cache.PermissionCache;
import com.xsdq.polaris.infrastructure.transaction.CleanupOutbox;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Cache-aside装饰器: 在{@link PermissionRepository}查询路径上为细粒度权限增加缓存.
 *
 * <p>事务内直接读取数据库。保存、删除和清理任务同事务提交，提交后异步失效缓存。
 *
 * @author XiaoYu
 * @since 2026/11/5 17:27
 */
@Repository
@Primary
public class CachingPermissionRepository implements PermissionRepository {

	private final PermissionRepository delegate;
	private final PermissionCache permissionCache;
	private final CleanupOutbox outbox;

	public CachingPermissionRepository(
			@Qualifier("permissionRepositoryImpl") PermissionRepository delegate,
			PermissionCache permissionCache,
			CleanupOutbox outbox) {
		this.outbox = outbox;
		this.delegate = delegate;
		this.permissionCache = permissionCache;
	}

	@Override
	public Optional<Permission> findById(PermissionId id) {
		if (TransactionSynchronizationManager.isActualTransactionActive()) return delegate.findById(id);
		Optional<Permission> cached = permissionCache.find(id.value());
		if (cached.isPresent()) {
			return cached;
		}

		// 未命中则查库并回填缓存; 查库同样不存在时不缓存(无负缓存).
		Optional<Permission> loaded = delegate.findById(id);
		loaded.ifPresent(this::cache);
		return loaded;
	}

	@Override
	public Optional<Permission> findByCode(PermissionEntity code) {
		if (TransactionSynchronizationManager.isActualTransactionActive()) return delegate.findByCode(code);
		Optional<Permission> cached = permissionCache.findByCode(code);
		if (cached.isPresent()) {
			return cached;
		}

		Optional<Permission> loaded = delegate.findByCode(code);
		loaded.ifPresent(this::cache);
		return loaded;
	}

	@Override
	public List<Permission> findByIds(Collection<PermissionId> ids) {
		if (TransactionSynchronizationManager.isActualTransactionActive()) return delegate.findByIds(ids);
		List<Long> idValues = ids.stream()
				.map(PermissionId::value)
				.toList();

		Map<Long, Permission> cached = permissionCache.findCached(idValues);
		if (cached.size() == idValues.size()) {
			return List.copyOf(cached.values());
		}

		List<PermissionId> missedIds = ids.stream()
				.filter(id -> !cached.containsKey(id.value()))
				.toList();

		List<Permission> permissions = new ArrayList<>(idValues.size());
		permissions.addAll(cached.values());
		for (Permission permission : delegate.findByIds(missedIds)) {
			permissions.add(cache(permission));
		}
		return permissions;
	}

	@Override
	public List<Permission> findAll() {
		if (TransactionSynchronizationManager.isActualTransactionActive()) return delegate.findAll();
		return permissionCache.findAll()
				.orElseGet(this::cacheAll);
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public PermissionId save(Permission permission) {
		PermissionId id = delegate.save(permission);
		outbox.permission(id.value());
		return id;
	}

	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void remove(Permission permission) {
		delegate.remove(permission);
		outbox.permission(permission.getId().value());
	}

	private Permission cache(Permission permission) {
		permissionCache.put(permission);
		return permission;
	}

	private List<Permission> cacheAll() {
		List<Permission> permissions = delegate.findAll();
		permissionCache.putAll(permissions);
		return permissions;
	}
}
