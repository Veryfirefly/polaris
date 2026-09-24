package com.xsdq.polaris.infrastructure.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.xsdq.polaris.domain.model.menu.AbstractMenu;
import com.xsdq.polaris.domain.model.menu.MenuId;
import com.xsdq.polaris.domain.repository.MenuRepository;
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
public class MenuRepositoryImpl implements MenuRepository {

	private final MenuMapper menuMapper;

	public MenuRepositoryImpl(MenuMapper menuMapper) {
		this.menuMapper = menuMapper;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends AbstractMenu> List<T> findAll() {
		return (List<T>) menuMapper.selectList(null)
				.stream()
				.map(MenuAssembler::toDomain)
				.toList();
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends AbstractMenu> List<T> findAllByIds(Collection<MenuId> menuIds) {
		return (List<T>) menuMapper.selectByIds(
					menuIds.stream()
							.map(MenuId::value)
							.collect(Collectors.toSet()))
				.stream()
				.map(MenuAssembler::toDomain)
				.toList();
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public <T extends AbstractMenu> Optional<T> findById(MenuId menuId) {
		MenuPO menuPO = menuMapper.selectById(menuId.value());
		if (menuPO == null)
			return Optional.empty();

		return (Optional<T>) Optional.of(MenuAssembler.toDomain(menuPO));
	}

	@Override
	public void save(AbstractMenu menu) {
		MenuPO menuPO = MenuAssembler.toPO(menu);
		menuMapper.insertOrUpdate(menuPO);
	}

	@Override
	public void remove(AbstractMenu menu) {
		menuMapper.deleteById(menu.getId().value());
	}
}
