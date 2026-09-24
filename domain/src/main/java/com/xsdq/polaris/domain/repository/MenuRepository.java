package com.xsdq.polaris.domain.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.xsdq.polaris.domain.model.menu.AbstractMenu;
import com.xsdq.polaris.domain.model.menu.BackendMenu;
import com.xsdq.polaris.domain.model.menu.FrontendMenu;
import com.xsdq.polaris.domain.model.menu.MenuId;

/**
 * 我们在领域对象创建时区分出前端{@link FrontendMenu}和后端{@link BackendMenu}菜单资源,
 *
 *
 * @author XiaoYu
 * @since 2026/9/2 16:41
 */
public interface MenuRepository {

	/**
	 * 查找所有菜单项, 不区分{@link FrontendMenu}和{@link BackendMenu}
	 *
	 * @return 菜单集合
	 */
	<T extends AbstractMenu> List<T> findAll();

	/**
	 * 查找租户内配置的菜单项, 不区分{@link FrontendMenu}和{@link BackendMenu}
	 *
	 * @param <T> {@link AbstractMenu}的子类实现, 分为{@link FrontendMenu},{@link BackendMenu}
	 * @return 菜单集合
	 */
	<T extends AbstractMenu> List<T> findAllByIds(Collection<MenuId> menuIds);

	<T extends AbstractMenu> Optional<T> findById(MenuId menuId);

	void save(AbstractMenu menu);

	default List<BackendMenu> findAllBackendMenusByIds(Collection<MenuId> menuIds) {
		return findAllByIds(menuIds)
				.stream()
				.filter(AbstractMenu::isBackendMenu)
				.map(BackendMenu::toBackendMenu)
				.toList();
	}

	default List<FrontendMenu> findAllFrontendMenusByIds(Collection<MenuId> menuIds) {
		return findAllByIds(menuIds)
				.stream()
				.filter(AbstractMenu::isBackendMenu)
				.map(FrontendMenu::toFrontendMenu)
				.toList();
	}

	void remove(AbstractMenu menu);
}
