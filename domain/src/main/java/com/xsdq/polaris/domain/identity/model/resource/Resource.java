package com.xsdq.polaris.domain.identity.model.resource;

import com.xsdq.polaris.domain.identity.model.BaseEntity;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;

import java.time.LocalDateTime;

public abstract sealed class Resource extends BaseEntity
        permits FrontendResource, BackendResource {

    public static final ResourceId DEFAULT_PARENT_ID = ResourceId.of(0L);

    private final ResourceId id;
    private ResourceId parentId;
    // 创建menu的规则太过复杂所以不建议更改菜单类型, 一旦更改菜单类型, 则领域对象也需要转变. 如果有这方面的需求，可以将菜单删除后再添加
    private final ResourceType type;
    private boolean builtin;
    private String remark;
    private String title;

    public boolean isBuiltin() { return builtin; }

    public static Resource restoreProtection(Resource resource, boolean builtin) {
        if (builtin) resource.builtin = true;
        return resource;
    }

    public abstract ResourceName getName();
    public abstract int getSort();
    /** 仅接口和外链菜单直接绑定权限，站内菜单通过下级接口推导。 */
    public abstract PermissionId getPermissionId();

     Resource(ResourceId id,
                  ResourceId parentId,
                  ResourceType type,
                  String remark,
                  String title,
                  LocalDateTime createTime,
                  LocalDateTime updateTime) {
        super(createTime, updateTime);
        this.id = id;
        this.parentId = parentId;
        this.type = type;
        this.remark = remark;
        this.title = title;
    }

    public ResourceId getId() {
        return id;
    }

    public void changeParentId(ResourceId parentId) {
        if (builtin && !this.parentId.equals(parentId)) throw new IllegalArgumentException("核心资源不能移动");
        this.parentId = parentId;
        markUpdated();
    }

    public void changeTitle(String title) {
        if (title == null || title.isBlank() || title.length() > 64)
            throw new IllegalArgumentException("资源名称不能为空且不能超过 64 个字符");
        this.title = title;
        markUpdated();
    }

    public void changeRemark(String remark) {
        if (remark != null && remark.length() > 128) throw new IllegalArgumentException("备注不能超过 128 个字符");
        this.remark = remark;
        markUpdated();
    }

    public ResourceId getParentId() {
        return parentId;
    }

    public ResourceType getType() {
        return type;
    }

    public String getRemark() {
        return remark;
    }

    public String getTitle() {
        return title;
    }

    public boolean isBackendMenu() {
         return type == ResourceType.API;
    }

    public boolean isFrontendMenu() {
         return type == ResourceType.DIRECTORY || type == ResourceType.MENU;
    }
}
