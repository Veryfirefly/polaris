package com.xsdq.polaris.infrastructure.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsdq.polaris.infrastructure.persistence.TenantMenuPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 *
 * @author XiaoYu
 * @since 2026/9/9 17:28
 */
@Mapper
public interface TenantMenuMapper extends BaseMapper<TenantMenuPO> {

	TenantMenuPO selectByPrimaryKey(@Param("tenantId") Long tenantId, @Param("menuId") Long menuId);

	List<TenantMenuPO> selectListByTenantId(@Param("tenantId") Long tenantId);

	int updateEntity(TenantMenuPO entity);
}
