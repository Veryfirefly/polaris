package com.xsdq.polaris.console.controller.system;

import com.xsdq.polaris.application.audit.query.AuditQuery;
import com.xsdq.polaris.application.audit.service.AuditQueryAppService;
import com.xsdq.polaris.common.response.PageResponse;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;
import com.xsdq.polaris.console.web.AuditLogDetailResponse;
import com.xsdq.polaris.console.web.AuditLogSummaryResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/system/audit")
public class SystemAuditController {
  private final AuditQueryAppService service;

  public SystemAuditController(AuditQueryAppService service) {
    this.service = service;
  }

  @GetMapping("/logins")
  public PageResponse<AuditLogSummaryResponse> logins(@ModelAttribute AuditQuery query) {
    var page = service.listLoginLogs(query);
    return PageResponse.of(
        page.records().stream().map(AuditLogSummaryResponse::from).toList(),
        page.page(),
        page.size(),
        page.total());
  }

  @AuditOperation
  @GetMapping("/logins/{id}")
  public Response<AuditLogDetailResponse> login(@PathVariable long id) {
    return Response.ok(AuditLogDetailResponse.from(service.getLoginLog(id)));
  }

  @GetMapping("/operations")
  public PageResponse<AuditLogSummaryResponse> operations(@ModelAttribute AuditQuery query) {
    var page = service.listOperationLogs(query);
    return PageResponse.of(
        page.records().stream().map(AuditLogSummaryResponse::from).toList(),
        page.page(),
        page.size(),
        page.total());
  }

  @AuditOperation
  @GetMapping("/operations/{id}")
  public Response<AuditLogDetailResponse> operation(@PathVariable long id) {
    return Response.ok(AuditLogDetailResponse.from(service.getOperationLog(id)));
  }
}
