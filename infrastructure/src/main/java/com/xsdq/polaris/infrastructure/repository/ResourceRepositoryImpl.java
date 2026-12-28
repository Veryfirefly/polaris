package com.xsdq.polaris.infrastructure.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.identity.model.resource.Resource;
import com.xsdq.polaris.domain.identity.model.resource.ResourceId;
import com.xsdq.polaris.domain.identity.repository.ResourceRepository;
import com.xsdq.polaris.infrastructure.mapper.MenuMapper;
import com.xsdq.polaris.infrastructure.persistence.MenuPO;
import com.xsdq.polaris.infrastructure.persistence.assembler.MenuAssembler;

import org.springframework.stereotype.Repository;

/**
 *
 * @author XiaoYu
 * @since 2026/9/8 11:21
 */
@Repository
public class ResourceRepositoryImpl implements ResourceRepository {

	private final MenuMapper menuMapper;

	private final OperatorContext operator;

	public ResourceRepositoryImpl(MenuMapper menuMapper, OperatorContext operator) {
		this.operator = operator;
		this.menuMapper = menuMapper;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends Resource> List<T> findAll() {
		return (List<T>) menuMapper.selectList(null)
				.stream()
				.map(MenuAssembler::toDomain)
				.toList();
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends Resource> List<T> findAllByIds(Collection<ResourceId> resourceIds) {
		if (resourceIds.isEmpty()) return List.of();
		return (List<T>) menuMapper.selectByIds(
					resourceIds.stream()
							.map(ResourceId::value)
							.collect(Collectors.toSet()))
				.stream()
				.map(MenuAssembler::toDomain)
				.toList();
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public <T extends Resource> Optional<T> findById(ResourceId resourceId) {
		MenuPO menuPO = menuMapper.selectById(resourceId.value());
		if (menuPO == null)
			return Optional.empty();

		return (Optional<T>) Optional.of(MenuAssembler.toDomain(menuPO));
	}

	@Override
	public ResourceId save(Resource menu) {
		MenuPO menuPO = MenuAssembler.toPO(menu);
		menuMapper.insertOrUpdate(menuPO);
		return ResourceId.of(menuPO.getId());
	}

	@Override
	public void remove(Resource menu) {
		menuMapper.archiveById(menu.getId().value(), operator.currentId().value());
	}
}
