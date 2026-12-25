package com.xsdq.polaris.infrastructure.mapper;

import java.util.Set;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 *
 * @author XiaoYu
 * @since 2026/9/9 15:34
 */
@Mapper
public interface UserRoleRelationMapper extends RelationMapper {

	Set<Long> selectRoleIdsByUserId(Long userId);

	int archiveByRoleId(@Param("roleId") long roleId, @Param("actorId") long actorId);
}
