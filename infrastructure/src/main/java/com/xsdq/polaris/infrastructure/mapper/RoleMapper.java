package com.xsdq.polaris.infrastructure.mapper;

import java.util.List;

import com.xsdq.polaris.infrastructure.persistence.RolePO;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author XiaoYu
 * @since 2026/8/10 18:02
 */
@Mapper
public interface RoleMapper extends ArchivableMapper<RolePO> {

    List<RolePO> selectByTenantId(Long tenantId);

    List<Long> selectSystemAdminIdsForUpdate();
}
