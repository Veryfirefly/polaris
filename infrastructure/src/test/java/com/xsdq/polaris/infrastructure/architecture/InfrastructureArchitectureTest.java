package com.xsdq.polaris.infrastructure.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import static org.junit.Assert.*;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.xsdq.polaris.application.audit.port.LoginLogReader;
import com.xsdq.polaris.application.audit.port.OperationLogReader;
import com.xsdq.polaris.application.inventory.port.InventoryQueryReader;
import com.xsdq.polaris.application.inventory.port.InventorySheetReader;
import com.xsdq.polaris.application.inventory.port.PurchaseSupplyReader;
import com.xsdq.polaris.application.product.port.CatalogReader;
import com.xsdq.polaris.application.product.port.SkuUsageReader;

import org.apache.ibatis.annotations.Mapper;
import org.junit.Test;

import java.util.Set;

/** 检查直接及间接实现，保留 BaseMapper、归档基类和仓储装饰器。 */
public class InfrastructureArchitectureTest {
    private static final String ROOT = "com.xsdq.polaris.";
    private static final String INFRA = ROOT + "infrastructure.";
    private static final JavaClasses TYPES =
            new ClassFileImporter()
                    .withImportOption(new ImportOption.DoNotIncludeTests())
                    .importPackages(ROOT + "application", ROOT + "domain", ROOT + "infrastructure");

    // 按职责明确声明数据库查询端口。Excel 文件解析等外部能力不属于数据库查询。
    private static final Set<Class<?>> QUERY_PORTS =
            Set.of(
                    LoginLogReader.class,
                    OperationLogReader.class,
                    CatalogReader.class,
                    SkuUsageReader.class,
                    PurchaseSupplyReader.class,
                    InventoryQueryReader.class);

    @Test
    public void mappersCannotExtendPortsOrRepositories() {
        for (var type : TYPES) {
            if (!isMapper(type)) continue;
            for (var parent : type.getAllRawInterfaces()) {
                assertFalse(
                        type.getName() + " 继承了 " + parent.getName(),
                        isPort(parent) || isRepository(parent));
            }
        }
    }

    @Test
    public void mappersDoNotDependOnApplicationServices() {
        noClasses()
                .that()
                .resideInAPackage(INFRA + "mapper..")
                .or()
                .areAnnotatedWith(Mapper.class)
                .should()
                .dependOnClassesThat()
                .resideInAPackage(ROOT + "application.*.service..")
                .check(TYPES);
    }

    @Test
    public void repositoryImplementationsStayInRepositoryPackages() {
        for (var type : TYPES) {
            if (type.isInterface()) continue;
            if (type.getAllRawInterfaces().stream()
                    .anyMatch(InfrastructureArchitectureTest::isRepository)) {
                assertTrue(type.getName(), type.getName().startsWith(INFRA + "repository."));
            }
        }
    }

    @Test
    public void databaseQueryPortsHaveDedicatedAdapters() {
        for (var type : TYPES) {
            if (type.isInterface()
                    && isPort(type)
                    && type.getSimpleName().endsWith("Reader")
                    && !type.isEquivalentTo(InventorySheetReader.class)) {
                assertTrue("须明确查询端口的职责 " + type.getName(), QUERY_PORTS.contains(type.reflect()));
            }
        }
        for (var port : QUERY_PORTS) {
            var implementations =
                    TYPES.stream().filter(t -> !t.isInterface() && t.isAssignableTo(port)).toList();
            assertFalse(port.getName(), implementations.isEmpty());
            for (var impl : implementations) {
                assertTrue(impl.getName(), impl.getName().startsWith(INFRA + "query."));
            }
        }
    }

    private static boolean isPort(JavaClass type) {
        return type.getPackageName().startsWith(ROOT + "application.")
                && type.getName().contains(".port.");
    }

    private static boolean isRepository(JavaClass type) {
        return type.getPackageName().startsWith(ROOT + "domain.")
                && type.getName().contains(".repository.")
                && type.isInterface()
                && type.isTopLevelClass();
    }

    private static boolean isMapper(JavaClass type) {
        return type.isAnnotatedWith(Mapper.class)
                || (type.isInterface() && type.getName().startsWith(INFRA + "mapper."));
    }
}
