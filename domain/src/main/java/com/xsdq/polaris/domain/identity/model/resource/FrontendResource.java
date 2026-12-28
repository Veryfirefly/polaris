package com.xsdq.polaris.domain.identity.model.resource;

import com.xsdq.polaris.domain.identity.model.permission.PermissionId;

import java.time.LocalDateTime;

public final class FrontendResource extends Resource {

    private ResourceName name;
    private String component;
    private String redirect;
    private FrontendURI frontendUri;
    private int sort;
    private String icon;
    private boolean cacheable;
    private boolean hidden;
    private boolean hiddenHeader;
    private boolean hiddenChildrenInMenu;
    private String target;
    private PermissionId permissionId;

    FrontendResource(
            ResourceId id,
            ResourceId parentId,
            ResourceType resourceType,
            LocalDateTime createTime,
            LocalDateTime updateTime,
            ResourceName name,
            String component,
            String redirect,
            FrontendURI frontendUri,
            int sort,
            String icon,
            boolean cacheable,
            boolean hidden,
            boolean hiddenHeader,
            boolean hiddenChildrenInMenu,
            String target,
            String remark,
            String title) {
        super(id, parentId, resourceType,  remark, title, createTime, updateTime);
        this.name = name;
        this.component = component;
        this.redirect = redirect;
        this.frontendUri = frontendUri;
        this.sort = sort;
        this.icon = icon;
        this.cacheable = cacheable;
        this.hidden = hidden;
        this.hiddenHeader = hiddenHeader;
        this.hiddenChildrenInMenu = hiddenChildrenInMenu;
        this.target = target;
    }

    public void changeMenuName(ResourceName name) {
        this.name = name;
        markUpdated();
    }

    @Override
    public PermissionId getPermissionId() {
        return permissionId;
    }

    public boolean isExternalLink() {
        return frontendUri.isExternalLink();
    }

    public void changeExternalLink(FrontendURI address, PermissionId permissionId) {
        if (!isExternalLink()) throw new IllegalArgumentException("站内菜单不能改为外链");
        requireExternalLink(address, permissionId);
        this.frontendUri = address;
        this.permissionId = permissionId;
        this.target = "_blank";
        markUpdated();
    }

    private static void requireExternalLink(FrontendURI address, PermissionId permissionId) {
        if (address == null || !address.isExternalLink()) throw new IllegalArgumentException("请输入有效的 HTTP 或 HTTPS 地址");
        if (permissionId == null) throw new IllegalArgumentException("外链必须关联权限");
    }

    public void changeFrontendUri(FrontendURI frontendUri) {
        if (isExternalLink() || frontendUri.isExternalLink()) throw new IllegalArgumentException("请通过外链菜单维护地址和权限");
        this.frontendUri = frontendUri;
        markUpdated();
    }

    public void changeComponent(String component) {
        this.component = component;
        markUpdated();
    }

    public void changeRedirect(String redirect) {
        this.redirect = redirect;
        markUpdated();
    }

    public void changeSort(int sort) {
        this.sort = sort;
        markUpdated();
    }

    public void changeIcon(String icon) {
        this.icon = icon;
        markUpdated();
    }

    public void cacheable() {
        if (getType().cacheable()) {
            this.cacheable = true;
            markUpdated();
        }
    }

    public void uncacheable() {
        if (getType().cacheable()) {
            this.cacheable = false;
            markUpdated();
        }
    }

    public void hidden() {
        if (getType().canHideSelf()) {
            this.hidden = true;
            markUpdated();
        }
    }

    public void visible() {
        if (getType().canHideSelf()) {
            this.hidden = false;
            markUpdated();
        }
    }

    public void hiddenPageHeader() {
        if (getType().canHidePageHeader()) {
            this.hiddenHeader = true;
            markUpdated();
        }
    }

    public void visiblePageHeader() {
        if (getType().canHidePageHeader()) {
            this.hiddenHeader = false;
            markUpdated();
        }
    }

    public void hiddenChildrenInMenu() {
        if (getType().canHideChildrenInMenu()) {
            this.hiddenChildrenInMenu = true;
            markUpdated();
        }
    }

    public void visibleChildrenInMenu() {
        if (getType().canHideChildrenInMenu()) {
            this.hiddenChildrenInMenu = false;
            markUpdated();
        }
    }

    public void changeTarget(String target) {
        this.target = target;
        markUpdated();
    }

    public ResourceName getName() {
        return name;
    }

    public String getComponent() {
        return component;
    }

    public String getRedirect() {
        return redirect;
    }

    public FrontendURI getFrontendUri() {
        return frontendUri;
    }

    public int getSort() {
        return sort;
    }

    public String getIcon() {
        return icon;
    }

    public boolean isCacheable() {
        return cacheable;
    }

    public boolean isHidden() {
        return hidden;
    }

    public boolean isHiddenHeader() {
        return hiddenHeader;
    }

    public boolean isHiddenChildrenInMenu() {
        return hiddenChildrenInMenu;
    }

    public String getTarget() {
        return target;
    }

    public static FrontendResource createExternalLink(ResourceId id, ResourceId parentId, ResourceName name,
                                                      FrontendURI address, PermissionId permissionId, int sort,
                                                      String icon, String title, boolean hidden, String remark,
                                                      LocalDateTime created) {
        requireExternalLink(address, permissionId);
        var link = new FrontendResource(id, parentId, ResourceType.MENU, created, created, name, null, null,
                address, sort, icon, false, hidden, false, false, "_blank", remark, title);
        link.permissionId = permissionId;
        return link;
    }

    public static FrontendResource createDirectory(ResourceId id,
                                               ResourceName name,
                                               FrontendURI frontendUri,
                                               String redirect,
                                               int sort,
                                               String icon,
                                               String title,
                                               boolean hidden,
                                               String remark,
                                               LocalDateTime createTime) {
        if (frontendUri.isExternalLink()) throw new IllegalArgumentException("外链必须关联权限");
        return new FrontendResource(
                id,
                DEFAULT_PARENT_ID,
                ResourceType.DIRECTORY,
                createTime,
                createTime,
                name,
                null,
                redirect,
                frontendUri,
                sort,
                icon,
                false,
                hidden,
                false,
                false,
                null,
                remark,
                title
        );
    }

    public static FrontendResource createMenu(ResourceId id,
                                          ResourceId parentId,
                                          ResourceName name,
                                          FrontendURI frontendUri,
                                          String component,
                                          int sort,
                                          String icon,
                                          String title,
                                          boolean cacheable,
                                          boolean hidden,
                                          boolean hiddenHeader,
                                          boolean hiddenChildrenInMenu,
                                          String target,
                                          String remark,
                                          LocalDateTime createTime) {
        if (frontendUri.isExternalLink()) throw new IllegalArgumentException("外链必须关联权限");
        return new FrontendResource(
                id,
                parentId,
                ResourceType.MENU,
                createTime,
                createTime,
                name,
                component,
                null,
                frontendUri,
                sort,
                icon,
                cacheable,
                hidden,
                hiddenHeader,
                hiddenChildrenInMenu,
                target,
                remark,
                title
        );
    }

    public static FrontendResource reconstitute(ResourceId id,
                                            ResourceId parentId,
                                            ResourceType resourceType,
                                            LocalDateTime createTime,
                                            LocalDateTime updateTime,
                                            ResourceName name,
                                            String component,
                                            String redirect,
                                            FrontendURI frontendUri,
                                            int sort,
                                            String icon,
                                            boolean cacheable,
                                            boolean hidden,
                                            boolean hiddenHeader,
                                            boolean hiddenChildrenInMenu,
                                            String target,
                                            String remark,
                                            String title,
                                            PermissionId permissionId) {
        var page = new FrontendResource(
                id,
                parentId,
                resourceType,
                createTime,
                updateTime,
                name,
                component,
                redirect,
                frontendUri,
                sort,
                icon,
                cacheable,
                hidden,
                hiddenHeader,
                hiddenChildrenInMenu,
                target,
                remark,
                title
        );
        page.permissionId = frontendUri.isExternalLink() ? permissionId : null;
        return page;
    }

    public static FrontendResource toFrontendResource(Resource menu) {
        if (!menu.isFrontendMenu())
            throw new IllegalStateException("Not a frontend menu");
        return (FrontendResource) menu;
    }
}
