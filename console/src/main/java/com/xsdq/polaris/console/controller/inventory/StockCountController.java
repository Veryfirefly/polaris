package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountCommand;
import com.xsdq.polaris.application.inventory.command.count.ConfirmStockCountLineCommand;
import com.xsdq.polaris.application.inventory.command.count.StartStockCountCommand;
import com.xsdq.polaris.application.inventory.dto.preview.StockCountPreviewDTO;
import com.xsdq.polaris.application.inventory.service.count.StockCountAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class StockCountController {
    private final StockCountAppService service;

    public StockCountController(StockCountAppService service) {
        this.service = service;
    }

    @AuditOperation
    @PostMapping("/counts")
    public Response<Void> count(@RequestBody StartStockCountCommand cmd) {
        service.count(cmd);
        return Response.ok();
    }

    @AuditOperation(ignore = {"file"})
    @PostMapping("/counts/preview")
    public Response<List<StockCountPreviewDTO>> previewCounts(
            @RequestParam("file") MultipartFile file) throws IOException {
        return Response.ok(service.previewCounts(WorkbookUpload.read(file)));
    }

    @AuditOperation
    @PostMapping("/counts/{id}/confirm")
    public Response<Void> confirm(
            @PathVariable long id, @RequestBody ConfirmStockCountCommand cmd) {
        service.confirm(id, cmd);
        return Response.ok();
    }

    @AuditOperation(ignore = {"rows"})
    @PostMapping("/counts/confirm")
    public Response<Void> confirmAll(@RequestBody List<ConfirmStockCountLineCommand> rows) {
        service.confirmAll(rows);
        return Response.ok();
    }
}
