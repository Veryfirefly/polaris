package com.xsdq.polaris.application.inventory.dto.preview;

import com.xsdq.polaris.application.inventory.command.opening.OpeningStockCommand;

public record OpeningPreviewDTO(int row, OpeningStockCommand input, String error) {}
