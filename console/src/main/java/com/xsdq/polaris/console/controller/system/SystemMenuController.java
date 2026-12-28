package com.xsdq.polaris.console.controller.system;

import com.xsdq.polaris.console.audit.AuditOperation;

import com.xsdq.polaris.application.identity.command.menu.SaveMenuCommand;
import com.xsdq.polaris.application.identity.dto.menu.MenuRecordDTO;
import com.xsdq.polaris.application.identity.service.MenuManagementAppService;
import com.xsdq.polaris.common.response.Response;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/system/menus")
public class SystemMenuController {
  private final MenuManagementAppService menus;

  public SystemMenuController(MenuManagementAppService menus) {
    this.menus = menus;
  }

  @GetMapping
  public Response<List<MenuRecordDTO>> list() {
    return Response.ok(menus.list());
  }

  @AuditOperation
  @PostMapping
  public Response<Void> create(@RequestBody SaveMenuCommand command) {
    menus.save(null, command);
    return Response.ok();
  }

  @AuditOperation
  @PutMapping("/{id}")
  public Response<Void> update(@PathVariable long id, @RequestBody SaveMenuCommand command) {
    menus.save(id, command);
    return Response.ok();
  }

  @AuditOperation
  @DeleteMapping("/{id}")
  public Response<Void> delete(@PathVariable long id) {
    menus.remove(id);
    return Response.ok();
  }
}
