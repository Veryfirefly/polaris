package com.xsdq.polaris.application.product.port;

import com.xsdq.polaris.application.product.dto.catalog.CatalogDTO;

public interface CatalogReader {
    CatalogDTO read();

    String label(long id, boolean qr, String type);
}
