package com.xsdq.polaris.application.identity.assembler;

import com.xsdq.polaris.application.identity.dto.menu.MenuRecordDTO;
import com.xsdq.polaris.application.identity.dto.menu.MenuRouterDTO;
import com.xsdq.polaris.domain.identity.model.resource.BackendResource;
import com.xsdq.polaris.domain.identity.model.resource.FrontendResource;
import com.xsdq.polaris.domain.identity.model.resource.Resource;

public final class MenuAssembler {
    private MenuAssembler() {}

    public static MenuRecordDTO toRecordDTO(Resource node, String code) {
        if (node instanceof BackendResource api) {
            return new MenuRecordDTO(
                    api.getId().value(),
                    api.getParentId().value(),
                    api.getType().value(),
                    api.getTitle(),
                    api.getName().name(),
                    api.getSort(),
                    api.getRemark(),
                    api.isBuiltin(),
                    null,
                    null,
                    null,
                    null,
                    false,
                    false,
                    false,
                    false,
                    null,
                    api.getBackendUri().method(),
                    api.getBackendUri().path(),
                    api.getPermissionId().value(),
                    code);
        }
        FrontendResource page = (FrontendResource) node;
        return new MenuRecordDTO(
                page.getId().value(),
                page.getParentId().value(),
                page.getType().value(),
                page.getTitle(),
                page.getName().name(),
                page.getSort(),
                page.getRemark(),
                page.isBuiltin(),
                page.getFrontendUri().uri().toString(),
                page.getComponent(),
                page.getRedirect(),
                page.getIcon(),
                page.isHidden(),
                page.isCacheable(),
                page.isHiddenHeader(),
                page.isHiddenChildrenInMenu(),
                page.getTarget(),
                null,
                null,
                page.getPermissionId() == null ? null : page.getPermissionId().value(),
                code);
    }

    public static MenuRouterDTO toRouterDTO(FrontendResource menu) {
        return new MenuRouterDTO(
                menu.getId().value(),
                menu.getParentId().value(),
                menu.getName().name(),
                menu.getFrontendUri().uri().toString(),
                menu.getComponent(),
                menu.getRedirect(),
                menu.getIcon(),
                menu.getTitle(),
                menu.getSort(),
                menu.isHidden(),
                menu.isCacheable(),
                menu.isHiddenHeader(),
                menu.isHiddenChildrenInMenu(),
                menu.getTarget());
    }
}
