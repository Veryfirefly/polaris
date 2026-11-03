package com.xsdq.polaris.domain.model.resource;

import com.xsdq.polaris.domain.model.role.PermissionId;

import java.time.LocalDateTime;

public final class BackendResource extends Resource {

    private BackendURI backendUri;
    private PermissionId permissionId;

    BackendResource(
            ResourceId id,
            ResourceId parentId,
            ResourceType type,
            LocalDateTime createTime,
            LocalDateTime updateTime,
            BackendURI backendUri,
            PermissionId permissionId,
            String remark,
            String title) {
        super(id, parentId, type, remark, title, createTime, updateTime);
        this.backendUri = backendUri;
        this.permissionId = permissionId;
    }

    public void changeBackendUri(BackendURI backendUri) {
        this.backendUri = backendUri;
        markUpdated();
    }

    public void changePermissionId(PermissionId permissionId) {
        this.permissionId = permissionId;
        markUpdated();
    }

    public BackendURI getBackendUri() {
        return backendUri;
    }

    public PermissionId getPermissionId() {
        return permissionId;
    }

    public static BackendResource create(ResourceId id,
                                     ResourceId parentId,
                                     BackendURI backendUri,
                                     PermissionId permissionId,
                                     String remark,
                                     String title,
                                     LocalDateTime createTime) {
        return new BackendResource(
                id,
                parentId,
                ResourceType.API,
                createTime,
                createTime,
                backendUri,
                permissionId,
                remark,
                title
        );
    }

    public static BackendResource reconstitute(ResourceId id,
                                           ResourceId parentId,
                                           ResourceType type,
                                           LocalDateTime createTime,
                                           LocalDateTime updateTime,
                                           BackendURI backendUri,
                                           PermissionId permissionId,
                                           String remark,
                                           String title) {
        return new BackendResource(
                id,
                parentId,
                type,
                createTime,
                updateTime,
                backendUri,
                permissionId,
                remark,
                title
        );
    }

    public static BackendResource toBackendResource(Resource menu) {
        if (!menu.isBackendMenu())
            throw new IllegalStateException("Not a backend menu");
        return (BackendResource) menu;
    }
}
