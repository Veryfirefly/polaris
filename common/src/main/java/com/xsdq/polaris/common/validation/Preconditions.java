package com.xsdq.polaris.common.validation;

public final class Preconditions {
    private Preconditions() {}

    public static String text(String value, int max) {
        require(
                value != null && !value.isBlank() && value.trim().length() <= max,
                "必填内容为空或超过 " + max + " 字");
        return value.trim();
    }

    public static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
}
