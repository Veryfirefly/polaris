package com.xsdq.polaris.infrastructure.mapper;

import static org.junit.Assert.*;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.xsdq.polaris.application.audit.dto.LoginLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.LoginLogSummaryDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogDetailDTO;
import com.xsdq.polaris.application.audit.dto.OperationLogSummaryDTO;
import com.xsdq.polaris.application.inventory.dto.ArrivalAllocationDTO;
import com.xsdq.polaris.application.inventory.dto.IncomingSupplyDTO;
import com.xsdq.polaris.application.inventory.dto.StockCountSnapshotDTO;
import com.xsdq.polaris.application.inventory.dto.StockFlowDTO;
import com.xsdq.polaris.application.procurement.dto.PendingOrderLineDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseBalanceDTO;
import com.xsdq.polaris.application.procurement.dto.ReceivedLineDTO;
import com.xsdq.polaris.application.product.dto.catalog.CatalogReferenceDTO;
import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.application.product.dto.product.SpecificationImpactDTO;
import com.xsdq.polaris.domain.inventory.model.defect.Defect;
import com.xsdq.polaris.domain.inventory.model.reservation.Reservation;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.procurement.model.returns.PurchaseReturn;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.session.Configuration;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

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

  @Test public void businessQueriesResolveDomainResultTypes() {
    assertEquals(Reservation.class, resultType(InventoryMapper.class, "hold"));
    assertEquals(Defect.class, resultType(InventoryMapper.class, "defect"));
    assertEquals(StockRepository.Material.class, resultType(StockMapper.class, "materials"));
    assertEquals(PurchaseReturn.class, resultType(PurchaseMapper.class, "lockReturn"));
    assertEquals(SpecificationImpactDTO.class, resultType(ProfileMapper.class, "usage"));
  }

  @Test public void catalogOnlyLocksVariantsWhenLoadingTheAggregate() {
    assertTrue(sql(CatalogMapper.class, "lock", Map.of("id", 1L)).getSql().strip().endsWith("FOR UPDATE"));
    assertTrue(sql(CatalogMapper.class, "items", Map.of("spuId", 1L)).getSql().strip().endsWith("FOR UPDATE"));
    assertFalse(sql(CatalogMapper.class, "items", Map.of()).getSql().contains("FOR UPDATE"));
  }

  @Test public void queriesResolveApplicationResultTypes() {
    assertEquals(LoginLogSummaryDTO.class, resultType(LoginLogMapper.class, "list"));
    assertEquals(LoginLogDetailDTO.class, resultType(LoginLogMapper.class, "detail"));
    assertEquals(OperationLogSummaryDTO.class, resultType(OperationLogMapper.class, "list"));
    assertEquals(OperationLogDetailDTO.class, resultType(OperationLogMapper.class, "detail"));
    assertEquals(CatalogReferenceDTO.class, resultType(CatalogMapper.class, "references"));
    assertEquals(ProductFamilyDTO.class, resultType(CatalogMapper.class, "families"));
    assertEquals(ProductFamilyDTO.class, resultType(CatalogMapper.class, "lock"));
    assertEquals(IncomingSupplyDTO.class, resultType(InventoryMapper.class, "supply"));
    assertEquals(ArrivalAllocationDTO.class, resultType(InventoryMapper.class, "links"));
    assertEquals(StockCountSnapshotDTO.class, resultType(InventoryMapper.class, "snapshot"));
    assertEquals(StockFlowDTO.class, resultType(InventoryMapper.class, "flow"));
    assertEquals(ReceivedLineDTO.class, resultType(PurchaseMapper.class, "received"));
    assertEquals(PurchaseBalanceDTO.class, resultType(PurchaseMapper.class, "lock"));
    assertEquals(PendingOrderLineDTO.class, resultType(PurchaseMapper.class, "pending"));
  }

  private Class<?> resultType(Class<?> mapper, String method) {
    return configuration.getMappedStatement(mapper.getName() + "." + method).getResultMaps().getFirst().getType();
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
