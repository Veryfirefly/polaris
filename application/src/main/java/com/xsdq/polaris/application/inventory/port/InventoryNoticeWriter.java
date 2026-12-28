package com.xsdq.polaris.application.inventory.port;

public interface InventoryNoticeWriter {
    int notice(String ref, long user, String message);
}
