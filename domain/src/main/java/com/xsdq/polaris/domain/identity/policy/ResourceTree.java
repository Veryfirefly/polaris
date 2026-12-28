package com.xsdq.polaris.domain.identity.policy;

import com.xsdq.polaris.domain.identity.model.resource.*;
import com.xsdq.polaris.domain.identity.model.permission.PermissionId;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ResourceTree {
  private final Map<ResourceId, Resource> nodes;

  public ResourceTree(Collection<Resource> resources) {
    nodes = resources.stream().collect(Collectors.toMap(Resource::getId, Function.identity()));
  }

  public void validate(Resource resource) {
    ResourceId parentId = resource.getParentId();
    Resource parent = nodes.get(parentId);
    if (parent instanceof FrontendResource page && page.isExternalLink())
      throw new IllegalArgumentException("外链不能添加下级节点");
    if (resource.isBackendMenu()) {
      if (parent == null || parent.getType() != ResourceType.MENU)
        throw new IllegalArgumentException("接口必须归属于菜单");
    } else if (!Resource.DEFAULT_PARENT_ID.equals(parentId)
        && (parent == null || parent.getType() != ResourceType.DIRECTORY)) {
      throw new IllegalArgumentException("目录和菜单只能添加在根节点或目录下");
    }
    Set<ResourceId> visited = new HashSet<>();
    visited.add(resource.getId());
    while (parent != null) {
      if (!visited.add(parent.getId())) throw new IllegalArgumentException("不能移动到自身或子节点下");
      parent = nodes.get(parent.getParentId());
    }
    for (Resource node : nodes.values()) {
      if (node.getId().equals(resource.getId())) continue;
      if (node.getName().equals(resource.getName())) throw new IllegalArgumentException("标识已存在");
      if (node instanceof FrontendResource other && resource instanceof FrontendResource page
          && other.getFrontendUri().equals(page.getFrontendUri()))
        throw new IllegalArgumentException("路由路径已存在");
    }
  }

  public void requireRemovable(Resource resource) {
    if (resource.isBuiltin()) throw new IllegalArgumentException("不能删除系统核心资源");
    List<String> children = nodes.values().stream()
        .filter(node -> node.getParentId().equals(resource.getId())).map(Resource::getTitle).toList();
    if (!children.isEmpty()) throw new IllegalArgumentException("请先处理子节点: " + String.join("、", children));
  }

  public List<FrontendResource> visible(Set<PermissionId> granted) {
    Set<ResourceId> visible = new HashSet<>();
    for (Resource node : nodes.values()) {
      if (node.getPermissionId() == null || !granted.contains(node.getPermissionId())) continue;
      if (node instanceof FrontendResource link) {
        if (link.isHidden()) continue;
        visible.add(link.getId());
      }
      Resource parent = nodes.get(node.getParentId());
      while (parent instanceof FrontendResource folder && !folder.isExternalLink() && visible.add(parent.getId())) {
        parent = nodes.get(parent.getParentId());
      }
    }
    return visible.stream().map(nodes::get).map(FrontendResource.class::cast)
        .sorted(Comparator.comparingInt(FrontendResource::getSort).thenComparingLong(page -> page.getId().value()))
        .toList();
  }
}
