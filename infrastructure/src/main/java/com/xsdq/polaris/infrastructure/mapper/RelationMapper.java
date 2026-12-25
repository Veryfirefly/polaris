package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.infrastructure.persistence.RelationRow;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/** 关联表共用的批量操作，具体表和字段由各自的 Mapper XML 指定。 */
public interface RelationMapper {
    List<RelationRow> selectActive(@Param("ownerIds") Collection<Long> ownerIds);

    int archiveTargets(@Param("ownerId") long ownerId, @Param("targetIds") Collection<Long> targetIds,
                       @Param("actorId") long actorId);

    int insertTargets(@Param("ownerId") long ownerId, @Param("targetIds") Collection<Long> targetIds,
                      @Param("actorId") long actorId);
}
