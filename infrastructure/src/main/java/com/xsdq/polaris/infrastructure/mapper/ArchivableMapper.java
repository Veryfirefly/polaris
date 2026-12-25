package com.xsdq.polaris.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

public interface ArchivableMapper<T> extends BaseMapper<T> {
    int archiveById(@Param("id") long id, @Param("actorId") long actorId);
}
