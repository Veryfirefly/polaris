package com.xsdq.polaris.infrastructure.mapper;

import java.util.Set;

import org.apache.ibatis.annotations.Mapper;

/**
 *
 * @author XiaoYu
 * @since 2026/9/9 16:00
 */
@Mapper
public interface RolePermissionRelationMapper extends RelationMapper {

	Set<Long> selectPermissionIdsByRoleId(Long roleId);
}
