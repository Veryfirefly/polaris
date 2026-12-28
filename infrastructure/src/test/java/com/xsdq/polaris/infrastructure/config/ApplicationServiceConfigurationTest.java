package com.xsdq.polaris.infrastructure.config;

import static org.junit.Assert.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xsdq.polaris.application.audit.port.LoginLogReader;
import com.xsdq.polaris.application.audit.port.OperationLogReader;
import com.xsdq.polaris.application.audit.service.AuditQueryAppService;
import com.xsdq.polaris.application.identity.port.ApiPatternPolicy;
import com.xsdq.polaris.application.identity.port.PasswordEncryptor;
import com.xsdq.polaris.application.identity.port.SessionCleanup;
import com.xsdq.polaris.application.identity.service.MenuManagementAppService;
import com.xsdq.polaris.application.identity.service.PermissionManagementAppService;
import com.xsdq.polaris.application.inventory.contract.adjustment.InventoryAdjustment;
import com.xsdq.polaris.application.inventory.contract.allocation.InventoryAllocation;
import com.xsdq.polaris.application.inventory.contract.receipt.InventoryReceipt;
import com.xsdq.polaris.application.inventory.contract.returns.InventoryReturn;
import com.xsdq.polaris.application.inventory.contract.reversal.InventoryReversal;
import com.xsdq.polaris.application.inventory.port.ArrivalAllocationStore;
import com.xsdq.polaris.application.inventory.port.DefectStore;
import com.xsdq.polaris.application.inventory.port.InventoryNoticeWriter;
import com.xsdq.polaris.application.inventory.port.InventoryQueryReader;
import com.xsdq.polaris.application.inventory.port.InventorySheetReader;
import com.xsdq.polaris.application.inventory.port.PurchaseSupplyReader;
import com.xsdq.polaris.application.inventory.port.ReservationStore;
import com.xsdq.polaris.application.inventory.port.StockCountStore;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.allocation.ArrivalAllocationAppService;
import com.xsdq.polaris.application.inventory.service.receipt.StockReceiptAppService;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationAppService;
import com.xsdq.polaris.application.inventory.service.reversal.StockReversalAppService;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.procurement.service.receipt.PurchaseReceiptAppService;
import com.xsdq.polaris.application.procurement.service.receipt.ReceiptReversalAppService;
import com.xsdq.polaris.application.product.contract.sku.SkuLookup;
import com.xsdq.polaris.application.product.contract.sku.SkuTradingPolicy;
import com.xsdq.polaris.application.product.port.CatalogReader;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.application.product.service.catalog.CatalogAppService;
import com.xsdq.polaris.application.product.service.profile.ProductAppService;
import com.xsdq.polaris.application.security.OperatorContext;
import com.xsdq.polaris.domain.identity.repository.PermissionRepository;
import com.xsdq.polaris.domain.identity.repository.ResourceRepository;
import com.xsdq.polaris.domain.identity.repository.RoleRepository;
import com.xsdq.polaris.domain.identity.repository.UserRepository;
import com.xsdq.polaris.domain.inventory.repository.StockRepository;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;
import com.xsdq.polaris.domain.product.repository.ProfileRepository;
import com.xsdq.polaris.infrastructure.cache.UserDetailsCache;

import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.lang.reflect.Proxy;
import java.util.List;

public class ApplicationServiceConfigurationTest {
    @Test
    public void servicesKeepBeanNamesAndShareInventoryContracts() {
        try (var context = new AnnotationConfigApplicationContext()) {
            var factory = context.getBeanFactory();
            for (var type :
                    List.of(
                            LoginLogReader.class,
                            OperationLogReader.class,
                            ApiPatternPolicy.class,
                            PasswordEncryptor.class,
                            SessionCleanup.class,
                            OperatorContext.class,
                            UserRepository.class,
                            RoleRepository.class,
                            PermissionRepository.class,
                            ResourceRepository.class,
                            CatalogRepository.class,
                            CatalogReader.class,
                            ProfileRepository.class,
                            InventoryQueryReader.class,
                            ReservationStore.class,
                            ArrivalAllocationStore.class,
                            StockCountStore.class,
                            DefectStore.class,
                            StockOperationStore.class,
                            InventoryNoticeWriter.class,
                            PurchaseSupplyReader.class,
                            SkuLookup.class,
                            SkuTradingPolicy.class,
                            SkuUsageReader.class,
                            InventorySheetReader.class,
                            StockRepository.class,
                            PurchaseStorePort.class)) {
                // 启动真实配置时不应调用数据库、缓存或其他外部能力。
                var stub =
                        Proxy.newProxyInstance(
                                type.getClassLoader(),
                                new Class<?>[] {type},
                                (proxy, method, args) -> {
                                    throw new AssertionError(method);
                                });
                factory.registerSingleton(type.getName(), stub);
            }
            factory.registerSingleton(
                    "userDetailsCache",
                    new UserDetailsCache(new StringRedisTemplate(), new ObjectMapper()));
            context.register(
                    ApplicationServiceConfiguration.class,
                    CatalogConfiguration.class,
                    InventoryConfiguration.class,
                    PurchasingConfiguration.class);
            context.refresh();

            context.getBean("menuManagementService", MenuManagementAppService.class);
            context.getBean("permissionManagementService", PermissionManagementAppService.class);
            context.getBean("auditQueryService", AuditQueryAppService.class);
            context.getBean("catalogService", CatalogAppService.class);
            context.getBean("productService", ProductAppService.class);
            assertFalse(context.containsBean("inventoryService"));
            context.getBean("reservations", ReservationAppService.class);
            assertFalse(context.containsBean("purchasingService"));
            context.getBean("purchaseReceiptService", PurchaseReceiptAppService.class);
            context.getBean("receiptReversalService", ReceiptReversalAppService.class);
            assertSame(
                    context.getBean("arrivalAllocationService", ArrivalAllocationAppService.class),
                    context.getBean(InventoryAllocation.class));
            assertSame(
                    context.getBean(InventoryReturn.class),
                    context.getBean(InventoryAdjustment.class));
            assertSame(
                    context.getBean(InventoryReceipt.class),
                    context.getBean(StockReceiptAppService.class));
            assertSame(
                    context.getBean(InventoryReversal.class),
                    context.getBean(StockReversalAppService.class));
            assertFalse(context.containsBean("inventoryStore"));
        }
    }
}
