package com.xsdq.polaris.application.inventory.dto.preview;

import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountLineCommand;

public record StockCountPreviewDTO(int row, ConfirmStockCountLineCommand input, String error) {}
