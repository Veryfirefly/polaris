package com.xsdq.polaris.application.identity.service;

import com.xsdq.polaris.domain.identity.model.resource.*;
import com.xsdq.polaris.domain.identity.model.permission.Permission;
import com.xsdq.polaris.domain.identity.model.role.Role;
import com.xsdq.polaris.domain.identity.model.user.User;
import java.util.LinkedHashMap;
import java.util.Map;

/** 仅声明明确允许留存的业务字段，集合在聚合发生变化之前复制。 */
final class AuditFields {
  private AuditFields() {}

  static Map<String, Object> snapshot(Object aggregate) {
    var fields = new LinkedHashMap<String, Object>();
    switch (aggregate) {
      case User user -> {
        fields.put("nickname", user.getNickname());
        fields.put("contact", user.getContact());
        fields.put("email", user.getEmail() == null ? null : user.getEmail().address());
        fields.put("address", user.getAddress());
        fields.put("status", user.getStatus().name());
        fields.put("roleIds", user.getRoleIds().stream().map(id -> id.value()).sorted().toList());
      }
      case Role role -> {
        fields.put("name", role.getName());
        fields.put("description", role.getDescription());
        fields.put("status", role.getStatus().name());
        fields.put("permissionIds", role.getPermissionIds().stream().map(id -> id.value()).sorted().toList());
      }
      case Permission permission -> {
        fields.put("name", permission.getName());
        fields.put("description", permission.getDescription());
        fields.put("entity", permission.getEntity().entity());
        fields.put("dependencyIds", permission.dependencies().stream().map(id -> id.value()).sorted().toList());
      }
      case Resource node -> {
        fields.put("title", node.getTitle());
        fields.put("parentId", node.getParentId().value());
        fields.put("permissionId", node.getPermissionId() == null ? null : node.getPermissionId().value());
        fields.put("sort", node.getSort());
        if (node instanceof FrontendResource page) {
          fields.put("path", page.getFrontendUri().uri().toString());
          fields.put("component", page.getComponent());
          fields.put("icon", page.getIcon());
          fields.put("hidden", page.isHidden());
          fields.put("cacheable", page.isCacheable());
          fields.put("hiddenHeader", page.isHiddenHeader());
          fields.put("hiddenChildrenInMenu", page.isHiddenChildrenInMenu());
        }
        if (node instanceof BackendResource api) {
          fields.put("method", api.getBackendUri().method());
          fields.put("url", api.getBackendUri().path());
        }
      }
      case null, default -> { }
    }
    return fields;
  }
}
