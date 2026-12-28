package com.xsdq.polaris.application.identity.command.menu;

public record SaveMenuCommand(
    long parentId, short type, String title, String name, int sort, String remark,
    String path, String component, String redirect, String icon, boolean hidden,
    boolean cacheable, boolean hiddenHeader, boolean hiddenChildrenInMenu,
    String target, String method, String url, Long permissionId) {
}
