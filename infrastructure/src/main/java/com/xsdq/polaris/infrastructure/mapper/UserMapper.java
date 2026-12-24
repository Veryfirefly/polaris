package com.xsdq.polaris.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xsdq.polaris.infrastructure.persistence.UserPO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * @author XiaoYu
 * @since 2026/8/10 18:00
 */
@Mapper
public interface UserMapper extends BaseMapper<UserPO> {

    UserPO selectByAccount(String account);

    UserPO selectByEmail(String email);

    List<UserPO> selectByTenantId(Long tenantId);
    @org.apache.ibatis.annotations.Select("""
        SELECT EXISTS(SELECT 1 FROM users u JOIN user_role_relations r ON r.user_id = u.id
        WHERE r.role_id = #{roleId} AND u.id <> #{excluded} AND u.status = 1
          AND r.deleted_at IS NULL AND u.deleted_at IS NULL)
        """)
    boolean hasOtherActiveMember(long roleId, long excluded);
}
