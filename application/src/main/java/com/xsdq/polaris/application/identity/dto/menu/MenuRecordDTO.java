package com.xsdq.polaris.application.identity.dto.menu;

public record MenuRecordDTO(
    long id, long parentId, short type, String title, String name, int sort, String remark, boolean builtin,
    String path, String component, String redirect, String icon, boolean hidden,
    boolean cacheable, boolean hiddenHeader, boolean hiddenChildrenInMenu,
    String target, String method, String url, Long permissionId, String permissionCode) {}
