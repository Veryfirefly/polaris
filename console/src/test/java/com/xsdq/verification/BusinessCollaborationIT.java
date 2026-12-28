package com.xsdq.verification;

import static org.junit.Assert.*;

import static java.math.BigDecimal.*;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountCommand;
import com.xsdq.polaris.application.inventory.command.count.StartStockCountCommand;
import com.xsdq.polaris.application.inventory.command.defect.ReportDefectCommand;
import com.xsdq.polaris.application.inventory.command.defect.ResolveDefectCommand;
import com.xsdq.polaris.application.inventory.command.opening.OpeningStockCommand;
import com.xsdq.polaris.application.inventory.command.reservation.AllocateArrivalCommand;
import com.xsdq.polaris.application.inventory.command.reservation.ReserveStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.CorrectStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.IssueStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.ReverseStockCommand;
import com.xsdq.polaris.application.inventory.contract.allocation.InventoryAllocation;
import com.xsdq.polaris.application.inventory.port.StockOperationStore;
import com.xsdq.polaris.application.inventory.service.allocation.ArrivalAllocationAppService;
import com.xsdq.polaris.application.inventory.service.correction.StockCorrectionAppService;
import com.xsdq.polaris.application.inventory.service.count.StockCountAppService;
import com.xsdq.polaris.application.inventory.service.defect.DefectAppService;
import com.xsdq.polaris.application.inventory.service.issue.StockIssueAppService;
import com.xsdq.polaris.application.inventory.service.movement.StockGain;
import com.xsdq.polaris.application.inventory.service.movement.StockOperationRecorder;
import com.xsdq.polaris.application.inventory.service.movement.StockWithdrawal;
import com.xsdq.polaris.application.inventory.service.opening.OpeningStockAppService;
import com.xsdq.polaris.application.inventory.service.query.InventoryQueryAppService;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationAppService;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationCoordinator;
import com.xsdq.polaris.application.inventory.service.reservation.ReservationReconciliation;
import com.xsdq.polaris.application.procurement.command.AdjustPurchaseCostCommand;
import com.xsdq.polaris.application.procurement.command.PurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.command.SavePurchasePartnerCommand;
import com.xsdq.polaris.application.procurement.command.order.ClosePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.command.order.CreatePurchaseOrderCommand;
import com.xsdq.polaris.application.procurement.command.receipt.ReceivePurchaseCommand;
import com.xsdq.polaris.application.procurement.command.receipt.ReverseReceiptCommand;
import com.xsdq.polaris.application.procurement.command.settlement.SettlePurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;
import com.xsdq.polaris.application.procurement.port.PurchaseStorePort;
import com.xsdq.polaris.application.procurement.service.adjustment.PurchaseCostAdjustmentAppService;
import com.xsdq.polaris.application.procurement.service.order.PurchaseOrderAppService;
import com.xsdq.polaris.application.procurement.service.partner.PurchasePartnerAppService;
import com.xsdq.polaris.application.procurement.service.preparation.PurchasePreparation;
import com.xsdq.polaris.application.procurement.service.query.PurchaseQueryAppService;
import com.xsdq.polaris.application.procurement.service.receipt.PurchaseReceiptAppService;
import com.xsdq.polaris.application.procurement.service.receipt.ReceiptReversalAppService;
import com.xsdq.polaris.application.procurement.service.returns.PurchaseReturnAppService;
import com.xsdq.polaris.application.product.command.catalog.SaveCategoryCommand;
import com.xsdq.polaris.application.product.command.product.CorrectSpecificationCommand;
import com.xsdq.polaris.application.product.command.product.SaveProductCommand;
import com.xsdq.polaris.application.product.contract.sku.SkuLookup;
import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.application.product.dto.product.ProductItemDTO;
import com.xsdq.polaris.application.product.dto.product.ProductProfileDTO;
import com.xsdq.polaris.application.product.dto.product.SpecificationDetailDTO;
import com.xsdq.polaris.application.product.port.CatalogReader;
import com.xsdq.polaris.application.product.port.SkuUsageReader;
import com.xsdq.polaris.application.product.query.ProductLabelQuery;
import com.xsdq.polaris.application.product.service.catalog.CatalogAppService;
import com.xsdq.polaris.application.product.service.correction.SpecificationCorrectionAppService;
import com.xsdq.polaris.application.product.service.profile.CatalogWriter;
import com.xsdq.polaris.application.product.service.profile.ProductAppService;
import com.xsdq.polaris.application.product.service.query.ProductQueryAppService;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.procurement.model.order.OrderLineId;
import com.xsdq.polaris.domain.product.model.product.Product.SpuId;
import com.xsdq.polaris.domain.product.model.product.SkuId;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;
import com.xsdq.polaris.infrastructure.security.PolarisUserDetails;

import org.junit.*;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

/** 只在隔离环境中执行。用真实应用服务创建测试数据，验证代理、Mapper、事务和并发。 */
public class BusinessCollaborationIT {
    private static ConfigurableApplicationContext context;
    private final PurchaseQueryAppService purchases =
            context.getBean(PurchaseQueryAppService.class);
    private final PurchaseOrderAppService purchaseOrders =
            context.getBean(PurchaseOrderAppService.class);
    private final PurchaseReceiptAppService receipts =
            context.getBean(PurchaseReceiptAppService.class);
    private final PurchaseReturnAppService returns =
            context.getBean(PurchaseReturnAppService.class);
    private final PurchaseCostAdjustmentAppService adjustments =
            context.getBean(PurchaseCostAdjustmentAppService.class);
    private final ReceiptReversalAppService reversals =
            context.getBean(ReceiptReversalAppService.class);
    private final InventoryQueryAppService inventory =
            context.getBean(InventoryQueryAppService.class);
    private final StockCountAppService counts = context.getBean(StockCountAppService.class);
    private final StockIssueAppService issues = context.getBean(StockIssueAppService.class);
    private final OpeningStockAppService opening = context.getBean(OpeningStockAppService.class);
    private final DefectAppService defects = context.getBean(DefectAppService.class);
    private final ArrivalAllocationAppService allocations =
            context.getBean(ArrivalAllocationAppService.class);
    private final ReservationAppService reservations = context.getBean(ReservationAppService.class);
    private final StockOperationStore operations = context.getBean(StockOperationStore.class);
    private final PurchaseStorePort orders = context.getBean(PurchaseStorePort.class);
    private final ProductQueryAppService productQuery =
            context.getBean(ProductQueryAppService.class);
    private final ProductAppService products = context.getBean(ProductAppService.class);
    private static long category;
    private static long supplier;
    private static long channel;

    @BeforeClass
    public static void start() {
        context = IsolatedApplication.start();
        signIn();
        try {
            category =
                    context.getBean(CatalogAppService.class)
                            .saveCategory(new SaveCategoryCommand(null, "集成验证", null, true));
            var service = context.getBean(PurchasePartnerAppService.class);
            supplier =
                    service.saveSupplier(
                            new SavePurchasePartnerCommand(null, "测试供货方", null, null, true));
            channel =
                    service.saveChannel(
                            new SavePurchasePartnerCommand(null, "测试渠道", null, null, true));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @AfterClass
    public static void stop() {
        if (context != null) context.close();
    }

    private static void signIn() {
        signInWith("group", "edit", "price");
    }

    private static void signInWith(String... actions) {
        var admin = new PolarisUserDetails();
        admin.setId(1L);
        var roles =
                List.of(actions).stream()
                        .map(action -> new SimpleGrantedAuthority("biz:product:" + action))
                        .toList();
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(admin, null, roles));
    }

    @Before
    public void authorize() {
        signIn();
    }

    @After
    public void clear() {
        SecurityContextHolder.clearContext();
    }

    private ProductItemDTO product(String name, boolean material) {
        var unit = new ProductItemDTO.Unit(material ? "米" : "个", ONE, TEN, List.of());
        return product(name, material, List.of(unit));
    }

    private ProductItemDTO product(String name, boolean material, List<ProductItemDTO.Unit> units) {
        return product(name, material, units, material ? "BATCH" : "FIFO", null);
    }

    private ProductItemDTO product(
            String name,
            boolean material,
            List<ProductItemDTO.Unit> units,
            String strategy,
            BigDecimal threshold) {
        var family = new ProductFamilyDTO(null, name, category, null, "GOODS", strategy, 0);
        var item =
                new ProductItemDTO(
                        null, 0, null, null, null, material, material, threshold, 0, false, true, 0,
                        units);
        var profile =
                new ProductProfileDTO(
                        "",
                        List.of(),
                        Map.of(),
                        List.of(new SpecificationDetailDTO(null, "", Map.of())));
        long id = products.save(new SaveProductCommand(family, List.of(item), profile, false));
        return productQuery.read().items().stream()
                .filter(it -> it.spuId() == id)
                .findFirst()
                .orElseThrow();
    }

    @Test
    public void catalogReaderAndLockedRepositoryPreserveUnitPricesAndBarcodeOrder() {
        var repository = context.getBean("catalogStore", CatalogRepository.class);
        var reader = context.getBean(CatalogReader.class);
        assertNotSame(repository, reader);
        var item =
                product(
                        "多单位",
                        false,
                        List.of(
                                new ProductItemDTO.Unit(
                                        "个", ONE, TEN, List.of("TEST001", "TEST002")),
                                new ProductItemDTO.Unit(
                                        "盒", TEN, valueOf(95), List.of("TEST003"))));
        assertEquals(List.of("TEST001", "TEST002"), item.units().getFirst().barcodes());
        assertEquals(List.of("TEST003"), item.units().getLast().barcodes());
        var id = new SpuId(item.spuId());
        assertThrows(IllegalTransactionStateException.class, () -> repository.variants(id));
        var tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        tx.executeWithoutResult(
                status -> {
                    assertEquals("多单位", repository.lock(id).product().name());
                    var locked = repository.variants(id).getFirst();
                    assertEquals(item.code(), locked.code());
                    assertEquals(item.id().longValue(), locked.id().value());
                    var units =
                            locked.variant().units().stream()
                                    .map(
                                            u ->
                                                    new ProductItemDTO.Unit(
                                                            u.name(),
                                                            u.factor(),
                                                            u.price(),
                                                            u.barcodes()))
                                    .toList();
                    assertEquals(item.units(), units);
                    repository.save(locked, 1L);
                    assertEquals(
                            locked.version() + 1, repository.variants(id).getFirst().version());
                    status.setRollbackOnly();
                });
        assertEquals(
                item,
                reader.read().items().stream()
                        .filter(v -> v.id().equals(item.id()))
                        .findFirst()
                        .orElseThrow());
    }

    @Test
    public void labelsEncodeTheActualSkuForBothFormats() throws Exception {
        var item = product("条码验证", false);
        var catalog = context.getBean(CatalogAppService.class);
        for (boolean qr : List.of(false, true)) {
            var uri = catalog.label(new ProductLabelQuery(item.id(), qr, "sku"));
            String prefix = "data:image/png;base64,";
            assertTrue(uri.startsWith(prefix));
            var png = Base64.getDecoder().decode(uri.substring(prefix.length()));
            var image = ImageIO.read(new ByteArrayInputStream(png));
            int width = image.getWidth(), height = image.getHeight();
            var source =
                    new RGBLuminanceSource(
                            width, height, image.getRGB(0, 0, width, height, null, 0, width));
            var result =
                    new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(source)));
            assertEquals(
                    qr ? BarcodeFormat.QR_CODE : BarcodeFormat.CODE_128, result.getBarcodeFormat());
            assertEquals(item.code(), result.getText());
        }
    }

    private PurchaseLineDTO line(
            Long orderLine, long sku, BigDecimal qty, Map<Long, BigDecimal> distribution) {
        return new PurchaseLineDTO(
                orderLine, sku, "个", qty, TEN, qty, null, null, null, null, distribution, null);
    }

    private long receive(String code, Long order, PurchaseLineDTO... lines) {
        return receipts.receive(
                new ReceivePurchaseCommand(
                        code, supplier, channel, order, ZERO, null, List.of(lines)));
    }

    private Map<String, Object> row(List<Map<String, Object>> data, String code) {
        return data.stream().filter(r -> code.equals(r.get("code"))).findFirst().orElseThrow();
    }

    private long id(Map<String, Object> row) {
        return ((Number) row.get("id")).longValue();
    }

    private void amount(Map<String, Object> row, String field, int expected) {
        var value = new BigDecimal(row.get(field).toString());
        assertEquals(field + " = " + value, 0, value.compareTo(valueOf(expected)));
    }

    private Map<String, Object> level(long sku) {
        return inventory.dashboard(true).levels().stream()
                .filter(r -> id(r) == sku)
                .findFirst()
                .orElseThrow();
    }

    @Test
    public void participationRequiresCompatibleWriteTransaction() {
        var allocation = context.getBean(InventoryAllocation.class);
        Runnable close = () -> allocation.closeOrderLine(new OrderLineId(99999L));
        assertThrows(IllegalTransactionStateException.class, close::run);
        var tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        assertThrows(
                IllegalTransactionStateException.class,
                () -> tx.executeWithoutResult(status -> close.run()));
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        tx.setReadOnly(true);
        assertThrows(
                IllegalTransactionStateException.class,
                () -> tx.executeWithoutResult(status -> close.run()));
        tx.setReadOnly(false);
        tx.executeWithoutResult(status -> close.run());
    }

    @Test
    public void failedAllocationRollsBackReceiptAndSuccessfulPartialDeliveryReservesStock() {
        long sku = product("预占商品", false).id();
        reservations.reserve(
                new ReserveStockCommand(
                        "HOLD", sku, null, null, TEN, "维修单", null, "REPAIR", null, null, false));
        long hold = id(row(inventory.dashboard(true).reservations(), "HOLD"));
        long order =
                purchaseOrders.order(
                        new CreatePurchaseOrderCommand(
                                "PO",
                                supplier,
                                channel,
                                null,
                                TEN,
                                null,
                                List.of(line(null, sku, TEN, null))));
        long lineId = orders.pending(order).getFirst().id();
        allocations.allocate(new AllocateArrivalCommand("LINK", sku, TEN, null, hold, lineId));
        amount(level(sku), "suggested", 0);
        // 调整分配却未填写原因。此时已写入订单进度、入库、流水、分配及通知，必须全部回滚。
        var before = inventory.dashboard(true);
        assertThrows(
                IllegalArgumentException.class,
                () -> receive("DELIVERY", order, line(lineId, sku, TWO, Map.of(hold, ONE))));
        assertEquals(0, orders.pending(order).getFirst().received().signum());
        var after = inventory.dashboard(true);
        assertEquals(before.batches(), after.batches());
        assertEquals(before.flows(), after.flows());
        assertEquals(before.notices(), after.notices());
        assertEquals(before.allocations(), after.allocations());
        long receipt = receive("DELIVERY", order, line(lineId, sku, TWO, null));
        amount(level(sku), "held", 2);
        amount(level(sku), "available", 0);
        amount(inventory.dashboard(true).batches().getFirst(), "totalCost", 22);
        assertThrows(
                IllegalArgumentException.class,
                () -> reversals.reverse(receipt, new ReverseReceiptCommand("CANNOT", "有关联")));
        assertFalse(operations.used("CANNOT"));
        purchaseOrders.close(order, new ClosePurchaseOrderCommand("剩余取消", true));
        amount(level(sku), "suggested", 8);
        issues.issue(new IssueStockCommand("TAKE", sku, null, null, ONE, "维修单", null, hold));
        amount(level(sku), "held", 1);
        amount(level(sku), "qty", 1);
    }

    @Test
    public void adjustmentReturnAndSettlementKeepTheBatchCost() {
        long sku = product("退货商品", false).id();
        long receipt = receive("IN", null, line(null, sku, TWO, null));
        long batch = orders.received(receipt).getFirst().batchId();
        adjustments.adjust(new AdjustPurchaseCostCommand("ADJUST", batch, TWO, "运费"));
        amount(row(purchases.dashboard().adjustments(), "ADJUST"), "stockDelta", 2);
        returns.returned(new PurchaseReturnCommand("RETURN", batch, null, ONE, TEN, ZERO, "退一件"));
        var result = row(purchases.dashboard().returns(), "RETURN");
        amount(result, "cost", 11);
        returns.settle(
                new SettlePurchaseReturnCommand("REFUND", id(result), TEN, "REFUND", true, null));
        amount(row(purchases.dashboard().returns(), "RETURN"), "profit", -1);
        amount(level(sku), "qty", 1);
    }

    @Test
    public void wholeReceiptReversalRestoresOrderAndCannotRepeat() {
        long sku = product("冲销商品", false).id();
        long order =
                purchaseOrders.order(
                        new CreatePurchaseOrderCommand(
                                "PO-REV",
                                supplier,
                                channel,
                                null,
                                ONE,
                                null,
                                List.of(line(null, sku, TWO, null))));
        long lineId = orders.pending(order).getFirst().id();
        long receipt = receive("IN-REV", order, line(lineId, sku, TWO, null));
        assertTrue(orders.pending(order).isEmpty());
        reversals.reverse(receipt, new ReverseReceiptCommand("REV", "整单冲销"));
        amount(level(sku), "qty", 0);
        assertEquals(0, orders.pending(order).getFirst().received().signum());
        assertThrows(
                IllegalArgumentException.class,
                () -> reversals.reverse(receipt, new ReverseReceiptCommand("REV2", "重复冲销")));
        assertFalse(operations.used("REV2"));
    }

    @Test
    public void aLaterBlockedBatchRollsBackEarlierReversalMovements() {
        long first = product("多行冲销甲", false).id();
        long second = product("多行冲销乙", false).id();
        long receipt =
                receive("MULTI", null, line(null, second, TWO, null), line(null, first, TWO, null));
        var lines = orders.received(receipt);
        assertEquals(first, lines.getFirst().skuId());
        issues.issue(
                new IssueStockCommand("MULTI-ISSUE", second, null, null, ONE, "零售", null, null));
        var before = inventory.dashboard(true);
        var error =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                reversals.reverse(
                                        receipt, new ReverseReceiptCommand("MULTI-REV", "整单冲销")));
        assertTrue(error.getMessage().contains("批次 " + lines.getLast().batchId() + " 已有后续业务"));
        assertFalse(operations.used("MULTI-REV"));
        var after = inventory.dashboard(true);
        assertEquals(before.batches(), after.batches());
        assertEquals(before.flows(), after.flows());
    }

    @Test
    public void materialValidationAndReverseLookupsUseTheLockedSku() {
        var item = product("线材", true);
        var sku = new SkuId(item.id());
        var lookup = context.getBean(SkuLookup.class);
        assertTrue(lookup.findByCodes(Set.of()).isEmpty());
        assertEquals(Map.of(item.code(), sku), lookup.findByCodes(Set.of(item.code(), "UNKNOWN")));
        var constraints = context.getBean(SkuUsageReader.class);
        assertNull(constraints.blockingStock(sku));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        opening.opening(
                                List.of(
                                        new OpeningStockCommand(
                                                "ROLL",
                                                item.id(),
                                                TEN,
                                                ONE,
                                                false,
                                                null,
                                                null,
                                                null,
                                                List.of(ONE),
                                                false,
                                                "数量错误"))));
        assertFalse(operations.used("ROLL"));
        opening.opening(
                List.of(
                        new OpeningStockCommand(
                                "ROLL",
                                item.id(),
                                TEN,
                                ONE,
                                false,
                                null,
                                null,
                                null,
                                List.of(valueOf(4), valueOf(6)),
                                false,
                                "初始化")));
        assertNotNull(constraints.blockingStock(sku));
        var impact = constraints.usage(item.spuId()).getFirst();
        assertEquals(sku.value(), impact.skuId());
        assertTrue(impact.used());
        assertEquals(1, impact.flows());
        assertEquals(0, impact.purchases());
        var before = inventory.dashboard(true);
        var batch = id(before.batches().getFirst());
        var material =
                id(
                        before.rolls().stream()
                                .filter(row -> ((Number) row.get("skuId")).longValue() == item.id())
                                .findFirst()
                                .orElseThrow());
        // 期初批次不允许采购退货，采购侧拒绝后库存侧的材料和流水也必须回滚。
        var failure =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                returns.returned(
                                        new PurchaseReturnCommand(
                                                "OPEN-RET",
                                                batch,
                                                material,
                                                ONE,
                                                TEN,
                                                ZERO,
                                                "退货")));
        assertEquals("仅可退回原采购批次", failure.getMessage());
        var after = inventory.dashboard(true);
        assertEquals(before.rolls(), after.rolls());
        assertEquals(before.flows(), after.flows());
        amount(level(item.id()), "qty", 10);
    }

    @Test
    public void countAndDefectMovementsRemainSeparate() {
        long sku = product("盘点商品", false).id();
        long receipt = receive("IN-COUNT", null, line(null, sku, TEN, null));
        long batch = orders.received(receipt).getFirst().batchId();
        counts.count(new StartStockCountCommand("CHECK", null, sku, batch, false));
        long count = id(row(inventory.dashboard(true).counts(), "CHECK"));
        counts.confirm(count, new ConfirmStockCountCommand(valueOf(9), null, "盘亏", null, false));
        amount(level(sku), "qty", 9);
        defects.defect(
                new ReportDefectCommand(
                        "DEFECT", sku, batch, null, ONE, "店内", "测试", null, null, "STORE"));
        amount(level(sku), "qty", 8);
        long defect = id(inventory.dashboard(true).defects().getFirst());
        defects.resolve(
                defect, new ResolveDefectCommand("RESTORE", sku, "修复", null, null, "RESTORE"));
        amount(level(sku), "qty", 9);
    }

    @Test
    public void concurrentIssuesCannotSpendTheSameUnit() throws Exception {
        long sku = product("并发商品", false).id();
        receive("IN-LAST", null, line(null, sku, ONE, null));
        var ready = new CyclicBarrier(2);
        try (var threads = Executors.newFixedThreadPool(2)) {
            var first = threads.submit(() -> compete(ready, sku, "SELL1"));
            var second = threads.submit(() -> compete(ready, sku, "SELL2"));
            assertNotEquals(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
        }
        amount(level(sku), "qty", 0);
        assertNotEquals(operations.used("SELL1"), operations.used("SELL2"));
    }

    private boolean compete(CyclicBarrier ready, long sku, String code) throws Exception {
        signIn();
        try {
            ready.await(5, TimeUnit.SECONDS);
            issues.issue(new IssueStockCommand(code, sku, null, null, ONE, code, null, null));
            return true;
        } catch (IllegalArgumentException failure) {
            assertTrue(failure.getMessage(), failure.getMessage().contains("可用库存不足"));
            return false;
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    public void internalWritersRequireAnOuterTransactionBeforeExecuting() {
        var calls =
                List.<Runnable>of(
                        () ->
                                context.getBean(StockGain.class)
                                        .gain(null, null, null, null, null, null),
                        () ->
                                context.getBean(StockWithdrawal.class)
                                        .withdraw(null, null, null, null, null),
                        () ->
                                context.getBean(StockOperationRecorder.class)
                                        .claim("NO-TX", "GAIN", "NO-TX", null),
                        () ->
                                context.getBean(ReservationCoordinator.class)
                                        .consume(1, null, ONE, "W"),
                        () ->
                                context.getBean(ReservationReconciliation.class)
                                        .reconcile(null, null, null, ONE, false),
                        () -> context.getBean(PurchasePreparation.class).prepareOrder(null),
                        () -> context.getBean(PurchasePreparation.class).prepareReceipt(null),
                        () -> context.getBean(CatalogWriter.class).saveFamily(null, null),
                        () -> context.getBean(CatalogWriter.class).saveSku(null, null, null, null));
        for (var call : calls) assertThrows(IllegalTransactionStateException.class, call::run);
        assertFalse(operations.used("NO-TX"));
    }

    @Test
    public void invalidSecondOpeningRollsBackFirstRowAndOperationCode() {
        var sku = product("期初回滚", false).id();
        var first =
                new OpeningStockCommand(
                        "OPEN-FIRST",
                        sku,
                        ONE,
                        TEN,
                        false,
                        null,
                        null,
                        null,
                        List.of(),
                        false,
                        "期初");
        var bad =
                new OpeningStockCommand(
                        "OPEN-BAD",
                        sku,
                        ONE,
                        TEN.negate(),
                        false,
                        null,
                        null,
                        null,
                        List.of(),
                        false,
                        "成本错误");
        var before = inventory.dashboard(true);
        var error =
                assertThrows(
                        IllegalArgumentException.class, () -> opening.opening(List.of(first, bad)));
        assertEquals("请输入有效的单位成本", error.getMessage());
        assertFalse(operations.used("OPEN-FIRST"));
        assertFalse(operations.used("OPEN-BAD"));
        var after = inventory.dashboard(true);
        assertEquals(before.flows(), after.flows());
        assertEquals(before.batches(), after.batches());
    }

    @Test
    public void countLossRequiresConfirmationAndOnlyConvertsTheConflictToShortage() {
        long sku = product("盘亏冲突", false).id();
        long receipt = receive("CONFLICT-IN", null, line(null, sku, TEN, null));
        long batch = orders.received(receipt).getFirst().batchId();
        reservations.reserve(
                new ReserveStockCommand(
                        "COUNT-HOLD",
                        sku,
                        null,
                        null,
                        valueOf(8),
                        "项目1",
                        null,
                        "PROJECT",
                        null,
                        null,
                        false));
        counts.count(new StartStockCountCommand("COUNT-CHECK", null, sku, batch, false));
        long id = id(row(inventory.dashboard(true).counts(), "COUNT-CHECK"));
        var error =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                counts.confirm(
                                        id,
                                        new ConfirmStockCountCommand(
                                                valueOf(6), null, "复盘", null, false)));
        assertTrue(error.getMessage().contains("盘亏将影响预占"));
        amount(level(sku), "qty", 10);
        amount(level(sku), "held", 8);
        counts.confirm(id, new ConfirmStockCountCommand(valueOf(6), null, "复盘", null, true));
        amount(level(sku), "qty", 6);
        amount(level(sku), "held", 6);
        amount(row(inventory.dashboard(true).reservations(), "COUNT-HOLD"), "shortage", 2);
    }

    @Test
    public void reversingALossRestoresStockAndCostOnlyOnce() {
        long sku = product("冲回盘亏", false).id();
        var corrections = context.getBean(StockCorrectionAppService.class);
        corrections.correct(
                new CorrectStockCommand("GAIN-TEST", sku, null, null, TEN, "盘盈", TWO, "GAIN"));
        corrections.correct(
                new CorrectStockCommand(
                        "LOSS-TEST", sku, null, null, ONE.negate(), "损失", null, "LOSS"));
        var flow = operations.openingFlows("LOSS-TEST").getFirst();
        amount(level(sku), "qty", 9);
        corrections.reverse(new ReverseStockCommand("UNDO-LOSS", sku, "复核", flow));
        amount(level(sku), "qty", 10);
        amount(inventory.dashboard(true).flows().getFirst(), "cost", 2);
        assertThrows(
                IllegalArgumentException.class,
                () -> corrections.reverse(new ReverseStockCommand("AGAIN-LOSS", sku, "重复", flow)));
        assertFalse(operations.used("AGAIN-LOSS"));
    }

    @Test
    public void correctionUsesItsDedicatedPermissionAndKeepsHistoricalStock() {
        var item = product("纠错测试", false);
        long sku = item.id();
        receive("CORRECT-IN", null, line(null, sku, ONE, null));
        var before = productQuery.read();
        var family =
                before.families().stream()
                        .filter(f -> f.id() == item.spuId())
                        .findFirst()
                        .orElseThrow();
        var impact =
                before.usage().stream().filter(u -> u.skuId() == sku).findFirst().orElseThrow();
        var detail = new SpecificationDetailDTO(sku, "M2", Map.of());
        var corrected = new ProductProfileDTO("", List.of(), Map.of(), List.of(detail));
        var error =
                assertThrows(
                        IllegalArgumentException.class,
                        () ->
                                products.save(
                                        new SaveProductCommand(
                                                family, List.of(item), corrected, false)));
        assertEquals("已有业务记录，请通过规格纠错修改", error.getMessage());
        var corrections = context.getBean(SpecificationCorrectionAppService.class);
        var command =
                new CorrectSpecificationCommand(
                        item.spuId(), family.version(), sku, detail, impact, "更正型号");
        var denied = assertThrows(BizException.class, () -> corrections.correct(command));
        assertEquals(BizCode.ACCESS_DENIED, denied.getBizCode());
        signInWith("correct");
        assertEquals(sku, corrections.correct(command));
        assertEquals(
                "M2",
                productQuery.read().profiles().get(item.spuId()).details().getFirst().model());
        amount(level(sku), "qty", 1);
    }

    @Test
    public void invalidSkuRollsBackAlreadySavedFamily() {
        var before = productQuery.read().families();
        var error =
                assertThrows(
                        IllegalArgumentException.class, () -> product("缺少单位", false, List.of()));
        assertEquals("至少配置基础单位", error.getMessage());
        assertEquals(before, productQuery.read().families());
    }

    @Test
    public void arrivalSplitsASpecificBatchWithoutMovingItsHeldStock() {
        var unit = new ProductItemDTO.Unit("个", ONE, TEN, List.of());
        long sku = product("分批预占", false, List.of(unit), "BATCH", null).id();
        long originalReceipt = receive("FIRST-BATCH", null, line(null, sku, TWO, null));
        long original = orders.received(originalReceipt).getFirst().batchId();
        reservations.reserve(
                new ReserveStockCommand(
                        "SPLIT-HOLD",
                        sku,
                        original,
                        null,
                        valueOf(5),
                        "跨批维修单",
                        null,
                        "REPAIR",
                        null,
                        null,
                        false));
        long hold = id(row(inventory.dashboard(true).reservations(), "SPLIT-HOLD"));
        long order =
                purchaseOrders.order(
                        new CreatePurchaseOrderCommand(
                                "SPLIT-ORDER",
                                supplier,
                                channel,
                                null,
                                ZERO,
                                null,
                                List.of(line(null, sku, valueOf(3), null))));
        long lineId = orders.pending(order).getFirst().id();
        allocations.allocate(
                new AllocateArrivalCommand("SPLIT-LINK", sku, valueOf(3), null, hold, lineId));
        long incoming = receive("SECOND-BATCH", order, line(lineId, sku, valueOf(3), null));
        long newBatch = orders.received(incoming).getFirst().batchId();
        var matches =
                inventory.dashboard(true).reservations().stream()
                        .filter(record -> "跨批维修单".equals(record.get("referenceNo")))
                        .toList();
        assertEquals(2, matches.size());
        var first = row(matches, "SPLIT-HOLD");
        var extra = matches.stream().filter(record -> id(record) != hold).findFirst().orElseThrow();
        assertEquals(original, ((Number) first.get("batchId")).longValue());
        assertEquals(newBatch, ((Number) extra.get("batchId")).longValue());
        amount(first, "requested", 2);
        amount(first, "held", 2);
        amount(extra, "held", 3);
        amount(level(sku), "available", 0);
        issues.issue(
                new IssueStockCommand("SPLIT-ISSUE", sku, null, null, TWO, "跨批维修单", null, hold));
        amount(level(sku), "held", 3);
        amount(level(sku), "qty", 3);
    }

    @Test
    public void cuttingSelectsShortestSuitableRollAndNotifiesBelowThreshold() {
        var unit = new ProductItemDTO.Unit("米", ONE, TEN, List.of());
        long sku = product("余料提醒", true, List.of(unit), "BATCH", TWO).id();
        opening.opening(
                List.of(
                        new OpeningStockCommand(
                                "CUT-OPEN",
                                sku,
                                TEN,
                                ONE,
                                false,
                                null,
                                null,
                                null,
                                List.of(valueOf(6), valueOf(4)),
                                false,
                                "期初")));
        issues.issue(
                new IssueStockCommand("CUT-ISSUE", sku, null, null, valueOf(3), "裁切单", null, null));
        var after = inventory.dashboard(true);
        var rolls =
                after.rolls().stream()
                        .filter(r -> ((Number) r.get("skuId")).longValue() == sku)
                        .toList();
        assertEquals(2, rolls.size());
        amount(rolls.getFirst(), "qty", 1);
        amount(rolls.getLast(), "qty", 6);
        assertTrue(
                after.notices().stream()
                        .anyMatch(
                                n ->
                                        "裁切单".equals(n.get("referenceNo"))
                                                && n.get("message")
                                                        .toString()
                                                        .contains("请保留或单独报损")));
        amount(level(sku), "qty", 7);
    }
}
