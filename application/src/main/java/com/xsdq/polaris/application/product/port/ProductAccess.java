package com.xsdq.polaris.application.product.port;

@FunctionalInterface
public interface ProductAccess {
    boolean has(String code);
}
