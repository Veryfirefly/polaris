package com.xsdq.polaris.application.inventory.port;

import com.xsdq.polaris.application.inventory.dto.preview.OpeningPreviewDTO;
import com.xsdq.polaris.application.inventory.dto.preview.StockCountPreviewDTO;
import com.xsdq.polaris.application.product.contract.sku.SkuLookup;

import java.util.List;
import java.util.Set;

public interface InventorySheetReader {
    List<OpeningPreviewDTO> preview(byte[] content, SkuLookup skus);

    List<StockCountPreviewDTO> counts(byte[] content, Set<Long> pending);
}
