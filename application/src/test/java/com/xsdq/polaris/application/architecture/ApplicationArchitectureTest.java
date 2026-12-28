package com.xsdq.polaris.application.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import static org.junit.Assert.assertTrue;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.xsdq.polaris.application.product.service.access.CatalogAccess;
import com.xsdq.polaris.application.product.service.attribute.AttributeLibrary;
import com.xsdq.polaris.application.transaction.ParticipatingWriteTransaction;
import com.xsdq.polaris.application.transaction.ReadTransaction;
import com.xsdq.polaris.application.transaction.WriteTransaction;
import com.xsdq.polaris.domain.identity.model.user.UserId;
import com.xsdq.polaris.domain.inventory.model.batch.BatchId;
import com.xsdq.polaris.domain.inventory.model.stock.MaterialId;
import com.xsdq.polaris.domain.inventory.model.stock.StockFlowId;
import com.xsdq.polaris.domain.procurement.model.order.ChannelId;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;
import com.xsdq.polaris.domain.procurement.model.order.SupplierId;
import com.xsdq.polaris.domain.procurement.model.receipt.ReceiptLineId;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.junit.Test;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Set;

public class ApplicationArchitectureTest {
    private static final String APP = "com.xsdq.polaris.application";
    private static final String DOMAIN = "com.xsdq.polaris.domain";
    private static final JavaClasses TYPES =
            new ClassFileImporter()
                    .withImportOption(new ImportOption.DoNotIncludeTests())
                    .importPackages(APP, DOMAIN);
    private static final Set<String> SHARED_IDS =
            Set.of(
                    UserId.class.getName(),
                    SkuId.class.getName(),
                    BatchId.class.getName(),
                    StockFlowId.class.getName(),
                    MaterialId.class.getName(),
                    SupplierId.class.getName(),
                    ChannelId.class.getName(),
                    OrderLineId.class.getName(),
                    ReceiptLineId.class.getName());

    @Test
    public void dependenciesPointInward() {
        classes()
                .that()
                .resideInAPackage(DOMAIN + "..")
                .should()
                .onlyDependOnClassesThat()
                .resideInAnyPackage("java..", "com.xsdq.polaris.common..", DOMAIN + "..")
                .check(TYPES);
        noClasses()
                .that()
                .resideInAPackage(APP + "..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "com.xsdq.polaris.infrastructure..",
                        "com.xsdq.polaris.console..",
                        "org.springframework.jdbc..",
                        "org.mybatis..",
                        "org.apache.ibatis..",
                        "com.baomidou..")
                .check(TYPES);
    }

    @Test
    public void applicationContextsHaveNoCycles() {
        slices().matching(APP + ".(*)..").should().beFreeOfCycles().check(TYPES);
    }

    @Test
    public void contextsOnlyShareContractsAndExplicitIdentifiers() {
        var violations = new ArrayList<String>();
        for (var origin : TYPES) {
            for (var dependency : origin.getDirectDependenciesFromSelf()) {
                if (!allowed(origin, dependency.getTargetClass()))
                    violations.add(dependency.getDescription());
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    private static boolean allowed(JavaClass origin, JavaClass target) {
        var pkg = target.getPackageName();
        if (!pkg.startsWith(APP + ".") && !pkg.startsWith(DOMAIN + ".")) return true;
        if (SHARED_IDS.contains(target.getName()) || isContract(target)) return true;
        if (isContract(origin)) return false;
        if (pkg.equals(APP + ".transaction")
                || pkg.equals(APP + ".security")
                || pkg.equals(APP + ".audit.capture")) return true;
        return context(origin).equals(context(target));
    }

    private static boolean isContract(JavaClass type) {
        return type.getName().startsWith(APP + ".") && type.getName().contains(".contract.");
    }

    private static String context(JavaClass type) {
        var pkg = type.getPackageName();
        if (pkg.equals(APP) || pkg.equals(DOMAIN)) return "";
        var path = pkg.substring((pkg.startsWith(APP) ? APP : DOMAIN).length() + 1);
        return path.split("[.]", 2)[0];
    }

    @Test
    public void portsAndContractsDoNotOrchestrateUseCases() {
        classes()
                .that()
                .resideInAPackage(APP + ".*.port..")
                .and()
                .areTopLevelClasses()
                .should()
                .beInterfaces()
                .check(TYPES);
        classes()
                .that()
                .resideInAPackage(APP + ".*.contract..")
                .and()
                .areTopLevelClasses()
                .and()
                .areNotRecords()
                .should()
                .beInterfaces()
                .check(TYPES);
        noClasses()
                .that()
                .resideInAnyPackage(
                        APP + ".*.port..", APP + ".*.assembler..", APP + ".*.contract..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage(APP + ".*.service..")
                .check(TYPES);
        noClasses()
                .that()
                .resideInAPackage(APP + ".*.assembler..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage(APP + ".*.port..")
                .check(TYPES);
    }

    @Test
    public void inventoryCollaborationsMustParticipateInTheCallersTransaction() throws Exception {
        int checked = 0;
        for (var type : TYPES) {
            if (!type.getName().startsWith(APP + ".inventory.service.")) continue;
            for (var contract : type.getRawInterfaces()) {
                if (!contract.getPackageName().startsWith(APP + ".inventory.contract.")) continue;
                for (var method : contract.reflect().getDeclaredMethods()) {
                    var implementation =
                            type.reflect().getMethod(method.getName(), method.getParameterTypes());
                    assertTrue(
                            implementation.toString(),
                            implementation.isAnnotationPresent(ParticipatingWriteTransaction.class)
                                    && !implementation.isAnnotationPresent(WriteTransaction.class));
                    checked++;
                }
            }
        }
        assertTrue(checked > 0);
    }

    @Test
    public void serviceCapabilitiesAreAcyclic() {
        for (var area : Set.of("inventory", "procurement", "product")) {
            slices().matching(APP + "." + area + ".service.(*)..")
                    .should()
                    .beFreeOfCycles()
                    .check(TYPES);
        }
    }

    @Test
    public void assemblersDoNotUseRepositories() {
        for (var type : TYPES) {
            if (!type.getPackageName().contains(".assembler")) continue;
            for (var dependency : type.getDirectDependenciesFromSelf()) {
                var target = dependency.getTargetClass();
                // Source、Revision 等嵌套值类型只承载数据，禁止依赖仓储本身。
                assertTrue(
                        dependency.getDescription(),
                        !target.getPackageName().contains(".repository") || target.isRecord());
            }
        }
    }

    @Test
    public void publicUseCasesDeclareTheirBoundaryAndWritersOnlyParticipate() {
        var readOnlyHelpers = Set.of(CatalogAccess.class, AttributeLibrary.class);
        var violations = new ArrayList<String>();
        for (var type : TYPES) {
            var pkg = type.getPackageName();
            if (!pkg.startsWith(APP + ".")
                    || !pkg.contains(".service")
                    || !type.isTopLevelClass()
                    || type.isInterface()
                    || type.isRecord()
                    || !Set.of("inventory", "procurement", "product").contains(context(type)))
                continue;
            if (!pkg.contains(".service.")) violations.add("缺少业务能力分包 " + type.getName());
            boolean service = type.getSimpleName().endsWith("AppService");
            for (var method : type.reflect().getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers()) || method.isSynthetic()) continue;
                boolean read = method.isAnnotationPresent(ReadTransaction.class);
                boolean write = method.isAnnotationPresent(WriteTransaction.class);
                boolean participate =
                        method.isAnnotationPresent(ParticipatingWriteTransaction.class);
                if (readOnlyHelpers.contains(type.reflect())) {
                    if (read || write || participate) violations.add("只读协作组件不得开启事务 " + method);
                    continue;
                }
                if ((read ? 1 : 0) + (write ? 1 : 0) + (participate ? 1 : 0) != 1)
                    violations.add("必须声明唯一事务边界 " + method);
                if (!service && !participate)
                    violations.add("用例须以 AppService 命名，内部协作写入须加入已有事务 " + method);
                if (Modifier.isFinal(method.getModifiers())
                        || Modifier.isFinal(type.reflect().getModifiers()))
                    violations.add("事务方法必须可被代理 " + method);
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }
}
