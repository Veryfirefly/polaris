package com.xsdq.polaris.infrastructure.repository.cache;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.domain.model.role.Permission;
import com.xsdq.polaris.domain.model.role.PermissionEntity;
import com.xsdq.polaris.domain.model.role.PermissionId;
import com.xsdq.polaris.domain.repository.PermissionRepository;

import org.springframework.data.redis.core.RedisTemplate;

/**
 *
 * @author XiaoYu
 * @since 2026/11/5 17:27
 */
public class CachePermissionRepository implements PermissionRepository {

	private RedisTemplate<String, Serializable> redisTemplate;

	@Override
	public Optional<Permission> findById(PermissionId id) {
		return Optional.empty();
	}

	@Override
	public Optional<Permission> findByCode(PermissionEntity code) {
		return Optional.empty();
	}

	@Override
	public List<Permission> findByIds(Collection<PermissionId> ids) {
		return List.of();
	}

	@Override
	public List<Permission> findAll() {
		return List.of();
	}

	@Override
	public void save(Permission permission) {

	}

	@Override
	public void remove(Permission permission) {

	}
}
