package com.xsdq.polaris.infrastructure.mapper;

import java.util.Set;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 *
 * @author XiaoYu
 * @since 2026/9/9 16:00
 */
@Mapper
public interface RoleMenuRelationMapper {

	Set<Long> selectMenuIdsByRoleId(Long roleId);

	int deleteByRoleId(Long roleId);

	int batchInsertRoleMenuRelations(@Param("roleId") Long roleId, @Param("menuIds") Set<Long> menuIds);
}
