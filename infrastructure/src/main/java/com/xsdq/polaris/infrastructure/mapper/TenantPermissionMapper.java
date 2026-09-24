package com.xsdq.polaris.infrastructure.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsdq.polaris.infrastructure.persistence.TenantPermissionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 *
 * @author XiaoYu
 * @since 2026/9/7 15:24
 */
@Mapper
public interface TenantPermissionMapper extends BaseMapper<TenantPermissionPO> {

	TenantPermissionPO selectByPrimaryKey(@Param("tenantId") Long tenantId, @Param("permissionId") Long permissionId);

	List<TenantPermissionPO> selectListByTenantId(@Param("tenantId") Long tenantId);

	int updateEntity(TenantPermissionPO entity);
}
