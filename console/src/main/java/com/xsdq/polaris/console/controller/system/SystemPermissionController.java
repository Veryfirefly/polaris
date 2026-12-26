package com.xsdq.polaris.console.controller.system;

import com.xsdq.polaris.console.audit.AuditOperation;
import com.xsdq.polaris.console.audit.AuditIgnore;

import com.xsdq.polaris.application.command.SavePermissionCommand;
import com.xsdq.polaris.application.dto.GrantImpactDTO;
import com.xsdq.polaris.application.dto.PermissionDefinitionDTO;
import com.xsdq.polaris.application.service.PermissionManagementService;
import com.xsdq.polaris.common.response.Response;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/system/permissions")
public class SystemPermissionController {
  private final PermissionManagementService permissions;

  public SystemPermissionController(PermissionManagementService permissions) {
    this.permissions = permissions;
  }

  @GetMapping
  public Response<List<PermissionDefinitionDTO>> listPermissions() {
    return Response.ok(permissions.list());
  }

  @AuditOperation
  @PostMapping
  public Response<Long> create(@RequestBody SavePermissionCommand input) {
    return Response.ok(permissions.create(input));
  }

  @AuditIgnore("仅预览授权影响，无持久化变更")
  @PostMapping("/{id}/preview")
  public Response<Set<GrantImpactDTO>> preview(@PathVariable long id, @RequestBody SavePermissionCommand input) {
    return Response.ok(permissions.preview(id, input));
  }

  @AuditOperation
  @PutMapping("/{id}")
  public Response<Void> update(@PathVariable long id, @RequestBody SavePermissionCommand input) {
    permissions.update(id, input);
    return Response.ok();
  }

  @AuditOperation
  @DeleteMapping("/{id}")
  public Response<Void> delete(@PathVariable long id) {
    permissions.remove(id);
    return Response.ok();
  }
}
