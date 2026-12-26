package com.xsdq.polaris.infrastructure.mapper;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.Configuration;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** 加载实际 XML，验证继承的 Mapper 方法、批量参数展开和行锁配置，无需连接开发库。 */
public class ManagementMapperTest {
  private static Configuration configuration;

  @BeforeClass public static void loadMappers() throws Exception {
    var factory = new MybatisSqlSessionFactoryBean();
    var variables = new java.util.Properties();
    variables.setProperty("adminLockSeconds", "3");
    factory.setConfigurationProperties(variables);
    factory.setDataSource(new DriverManagerDataSource());
    factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath:/mapper/*.xml"));
    configuration = factory.getObject().getConfiguration();
  }

  @Test public void eachRelationUsesItsOwnTableAndBindsEveryTarget() {
    checkRelation(UserRoleRelationMapper.class, "sys_user_role_relation");
    checkRelation(RolePermissionRelationMapper.class, "sys_role_permission_relation");
    checkRelation(PermissionDependencyMapper.class, "sys_permission_dependency");
  }

  private void checkRelation(Class<? extends RelationMapper> mapper, String table) {
    var owners = List.of(1L, 2L);
    var change = Map.of("ownerId", 1L, "targetIds", List.of(3L, 4L), "actorId", 5L);
    var read = sql(mapper, "selectActive", Map.of("ownerIds", owners));
    assertTrue(read.getSql().contains(table));
    assertTrue(read.getSql().contains("deleted_at IS NULL"));
    assertEquals(2, read.getParameterMappings().size());
    var archive = sql(mapper, "archiveTargets", change);
    assertTrue(archive.getSql().contains(table));
    assertTrue(archive.getSql().contains("deleted_at IS NULL"));
    assertEquals(4, archive.getParameterMappings().size());
    var insert = sql(mapper, "insertTargets", change);
    assertTrue(insert.getSql().contains(table));
    assertEquals(6, insert.getParameterMappings().size());
  }

  @Test public void entityArchivesPreserveEarlierAuditRecords() {
    for (var mapper : List.of(UserMapper.class, RoleMapper.class, MenuMapper.class, PermissionMapper.class)) {
      var archive = sql(mapper, "archiveById", Map.of("id", 1L, "actorId", 2L));
      assertTrue(archive.getSql().contains("deleted_at IS NULL"));
      assertTrue(archive.getSql().contains("deleted_by"));
      assertEquals(2, archive.getParameterMappings().size());
    }
  }

  @Test public void administrationLockAlwaysReachesDatabase() {
    var lock = configuration.getMappedStatement(RoleMapper.class.getName() + ".selectSystemAdminIdsForUpdate");
    assertEquals(Integer.valueOf(3), lock.getTimeout());
    assertTrue(lock.getBoundSql(null).getSql().contains("admin_key = 1"));
    assertFalse(lock.isUseCache());
    assertTrue(lock.isFlushCacheRequired());
    assertTrue(lock.getBoundSql(null).getSql().endsWith("FOR UPDATE"));
  }

  private BoundSql sql(Class<?> mapper, String method, Map<String, ?> params) {
    return configuration.getMappedStatement(mapper.getName() + "." + method).getBoundSql(params);
  }
}
