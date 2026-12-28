package com.xsdq.polaris.infrastructure.inventory;

import static org.junit.Assert.*;

import com.xsdq.polaris.domain.product.model.product.SkuId;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.Set;

public class OpeningSheetReaderTest {
    private final OpeningSheetReader reader = new OpeningSheetReader();

    private static byte[] file(String... rows) throws Exception {
        try (var workbook = new XSSFWorkbook();
                var bytes = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("库存");
            for (int i = 0; i < rows.length; i++) {
                var row = sheet.createRow(i);
                var fields = rows[i].split("\\|", -1);
                for (int j = 0; j < fields.length; j++) row.createCell(j).setCellValue(fields[j]);
            }
            workbook.write(bytes);
            return bytes.toByteArray();
        }
    }

    @Test
    public void previewIdentifiesDuplicatesAndUnknownProducts() throws Exception {
        var data =
                file(
                        "行号|SKU编码|数量|单位成本|估算|供应商ID|渠道ID|采购日期|各卷长度|不良品|原因",
                        "1|SKU-1|7.5|3|是|||2026-01-01|3,4.5|否|",
                        "1|SKU-1|4|3",
                        "2|SKU-2|2|1");
        var lines =
                reader.preview(
                        data,
                        codes -> {
                            assertEquals(Set.of("SKU-1", "SKU-2"), codes);
                            return Map.of("SKU-1", new SkuId(1));
                        });
        assertEquals(2, lines.getFirst().input().lengths().size());
        assertTrue(lines.getFirst().input().estimated());
        assertEquals("重复期初行号", lines.get(1).error());
        assertEquals("SKU 编码不存在", lines.getLast().error());
    }

    @Test
    public void countPreviewRejectsDuplicateClosedAndNegativeRows() throws Exception {
        var data =
                file(
                        "盘点明细ID|实盘数量|清点时间|盘盈单位成本|差异原因",
                        "1|6|2026-01-02 15:30|3|复点",
                        "1|1",
                        "2|1",
                        "3|-1");
        var result = reader.counts(data, Set.of(1L, 3L));
        assertEquals(15, result.getFirst().input().result().countedAt().getHour());
        assertEquals(3, result.stream().filter(x -> x.error() != null).count());
        assertFalse(result.getFirst().input().result().releaseConflicts());
    }
}
