package com.xsdq.polaris.application.dto;

import com.xsdq.polaris.domain.model.resource.*;

public record MenuRecordDTO(
    long id, long parentId, short type, String title, String name, int sort, String remark, boolean builtin,
    String path, String component, String redirect, String icon, boolean hidden,
    boolean cacheable, boolean hiddenHeader, boolean hiddenChildrenInMenu,
    String target, String method, String url, Long permissionId, String permissionCode) {

  public static MenuRecordDTO from(Resource node, String code) {
    if (node instanceof BackendResource api) {
      return new MenuRecordDTO(api.getId().value(), api.getParentId().value(), api.getType().value(),
          api.getTitle(), api.getName().name(), api.getSort(), api.getRemark(), api.isBuiltin(),
          null, null, null, null, false, false, false, false, null, api.getBackendUri().method(),
          api.getBackendUri().path(), api.getPermissionId().value(), code);
    }
    FrontendResource page = (FrontendResource) node;
    return new MenuRecordDTO(page.getId().value(), page.getParentId().value(), page.getType().value(),
        page.getTitle(), page.getName().name(), page.getSort(), page.getRemark(), page.isBuiltin(),
        page.getFrontendUri().uri().toString(), page.getComponent(), page.getRedirect(), page.getIcon(),
        page.isHidden(), page.isCacheable(), page.isHiddenHeader(), page.isHiddenChildrenInMenu(),
        page.getTarget(), null, null, page.getPermissionId() == null ? null : page.getPermissionId().value(), code);
  }
}
