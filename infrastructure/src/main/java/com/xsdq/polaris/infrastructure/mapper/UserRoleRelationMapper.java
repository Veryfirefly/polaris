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
public interface UserRoleRelationMapper {

	Set<Long> selectRoleIdsByUserId(Long userId);

	int deleteByUserId(Long userId);

	/**
	 * 删除角色的全部用户关联(删除角色时级联清理).
	 *
	 * @param roleId 角色ID
	 * @return mutations
	 */
	int deleteByRoleId(Long roleId);

	/**
	 * 批量新增user和role的关联关系, <strong>roleIds</strong>不能为空!
	 *
	 * @param userId 用户ID
	 * @param roleIds 角色ID集合
	 * @return mutations
	 */
	int batchInsertUserRoleRelations(@Param("userId") Long userId, @Param("roleIds") Set<Long> roleIds);
}
