package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.infrastructure.persistence.PermissionPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PermissionMapper extends ArchivableMapper<PermissionPO> {

    PermissionPO selectByCode(String code);
}
