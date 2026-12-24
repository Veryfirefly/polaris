package com.xsdq.polaris.infrastructure.mapper;

import java.util.Set;

import org.apache.ibatis.annotations.Mapper;

/**
 *
 * @author XiaoYu
 * @since 2026/9/9 15:34
 */
@Mapper
public interface UserRoleRelationMapper {

	Set<Long> selectRoleIdsByUserId(Long userId);
}
