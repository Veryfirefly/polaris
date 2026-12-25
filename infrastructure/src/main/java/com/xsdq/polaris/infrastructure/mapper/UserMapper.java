package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.infrastructure.persistence.UserPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author XiaoYu
 * @since 2026/8/10 18:00
 */
@Mapper
public interface UserMapper extends ArchivableMapper<UserPO> {

    int advanceSessionVersion(@Param("id") long id, @Param("previous") long previous,
                              @Param("requireActive") boolean requireActive);

    UserPO selectByAccount(String account);

    UserPO selectByEmail(String email);

    List<UserPO> selectByTenantId(Long tenantId);

    boolean hasOtherActiveMember(@Param("roleId") long roleId, @Param("excluded") long excluded);
}
