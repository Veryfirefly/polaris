package com.xsdq.polaris.infrastructure.inventory;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountCommand;
import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountLineCommand;
import com.xsdq.polaris.application.inventory.command.opening.OpeningStockCommand;
import com.xsdq.polaris.application.inventory.dto.preview.OpeningPreviewDTO;
import com.xsdq.polaris.application.inventory.dto.preview.StockCountPreviewDTO;
import com.xsdq.polaris.application.inventory.port.InventorySheetReader;
import com.xsdq.polaris.application.product.contract.sku.SkuLookup;
import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Component
public class OpeningSheetReader implements InventorySheetReader {
    private static final List<String> HEADERS =
            List.of(
                    "行号", "SKU编码", "数量", "单位成本", "估算", "供应商ID", "渠道ID", "采购日期", "各卷长度", "不良品",
                    "原因");

    public List<OpeningPreviewDTO> preview(byte[] file, SkuLookup lookup) {
        var seen = new HashSet<String>();
        var skus = new HashMap<String, SkuId>();
        return read(
                file,
                HEADERS,
                sheet -> {
                    var codes = new HashSet<String>();
                    for (var row : sheet) {
                        if (row.getRowNum() == 0) continue;
                        var cell = row.getCell(1);
                        // 公式由逐行校验返回原有错误，预取时不读取其内容。
                        if (cell != null && cell.getCellType() != CellType.FORMULA) {
                            codes.add(get(row, 1));
                        }
                    }
                    skus.putAll(lookup.findByCodes(codes));
                },
                row -> {
                    var code = text(get(row, 0), 64);
                    require(seen.add(code), "重复期初行号");
                    var sku = skus.get(get(row, 1));
                    require(sku != null, "SKU 编码不存在");
                    var qty = new BigDecimal(get(row, 2));
                    var cost = new BigDecimal(get(row, 3));
                    require(qty.signum() > 0 && cost.signum() >= 0, "数量或成本无效");
                    var lengths =
                            get(row, 8).isBlank()
                                    ? List.<BigDecimal>of()
                                    : Arrays.stream(get(row, 8).split("[,，]"))
                                            .map(String::trim)
                                            .map(BigDecimal::new)
                                            .toList();
                    var date = get(row, 7);
                    return new OpeningStockCommand(
                            code,
                            sku.value(),
                            qty,
                            cost,
                            flag(get(row, 4)),
                            id(get(row, 5)),
                            id(get(row, 6)),
                            date.isBlank() ? null : LocalDate.parse(date),
                            lengths,
                            flag(get(row, 9)),
                            get(row, 10));
                },
                OpeningPreviewDTO::new);
    }

    public List<StockCountPreviewDTO> counts(byte[] file, Set<Long> pending) {
        var seen = new HashSet<Long>();
        return read(
                file,
                List.of("盘点明细ID", "实盘数量", "清点时间", "盘盈单位成本", "差异原因"),
                sheet -> {},
                row -> {
                    long key = Long.parseLong(get(row, 0));
                    require(pending.contains(key), "盘点明细不存在或已确认");
                    require(seen.add(key), "重复盘点明细");
                    var qty = new BigDecimal(get(row, 1));
                    var raw = get(row, 2);
                    var at =
                            raw.isBlank()
                                    ? null
                                    : java.time.LocalDateTime.parse(raw.replace(' ', 'T'));
                    var price = get(row, 3).isBlank() ? null : new BigDecimal(get(row, 3));
                    require(
                            qty.signum() >= 0 && (price == null || price.signum() >= 0),
                            "实盘数量或成本无效");
                    return new ConfirmStockCountLineCommand(
                            key, new ConfirmStockCountCommand(qty, at, get(row, 4), price, false));
                },
                StockCountPreviewDTO::new);
    }

    private interface RowResult<T, R> {
        R create(int number, T value, String error);
    }

    private <T, R> List<R> read(
            byte[] file,
            List<String> headers,
            java.util.function.Consumer<Sheet> prepare,
            java.util.function.Function<Row, T> parse,
            RowResult<T, R> result) {
        var lines = new ArrayList<R>();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            var sheet = workbook.getSheetAt(0);
            require(sheet.getLastRowNum() <= 500, "一次导入不能超过 500 行");
            var header = sheet.getRow(0);
            require(header != null, "未找到表头");
            for (int i = 0; i < headers.size(); i++)
                require(
                        headers.get(i).equals(get(header, i)),
                        "第 " + (i + 1) + " 列应为 " + headers.get(i));
            prepare.accept(sheet);
            for (int n = 1; n <= sheet.getLastRowNum(); n++) {
                var row = sheet.getRow(n);
                if (row == null) continue;
                try {
                    lines.add(result.create(n + 1, parse.apply(row), null));
                } catch (NumberFormatException | java.time.DateTimeException e) {
                    lines.add(result.create(n + 1, null, "数字或日期格式错误"));
                } catch (IllegalArgumentException e) {
                    lines.add(result.create(n + 1, null, e.getMessage()));
                }
            }
            require(!lines.isEmpty(), "没有数据行");
            return lines;
        } catch (IOException
                | org.apache.poi.ooxml.POIXMLException
                | org.apache.poi.UnsupportedFileFormatException ex) {
            throw new IllegalArgumentException("请使用有效的 xlsx 工作簿");
        }
    }

    private boolean flag(String v) {
        require(v.isBlank() || List.of("是", "否", "1", "0").contains(v), "标记应为是或否");
        return "是".equals(v) || "1".equals(v);
    }

    private Long id(String v) {
        return v.isBlank() ? null : Long.valueOf(v);
    }

    private String get(Row row, int index) {
        var cell = row.getCell(index);
        if (cell == null) return "";
        require(cell.getCellType() != CellType.FORMULA, "请将公式转换为数值");
        if (cell.getCellType() == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell))
                return index == 7
                        ? cell.getLocalDateTimeCellValue().toLocalDate().toString()
                        : cell.getLocalDateTimeCellValue().toString();
            return BigDecimal.valueOf(cell.getNumericCellValue())
                    .stripTrailingZeros()
                    .toPlainString();
        }
        return cell.toString().trim();
    }
}
