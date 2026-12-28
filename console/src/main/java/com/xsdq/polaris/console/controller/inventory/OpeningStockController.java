package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.command.opening.OpeningStockCommand;
import com.xsdq.polaris.application.inventory.dto.preview.OpeningPreviewDTO;
import com.xsdq.polaris.application.inventory.service.opening.OpeningStockAppService;
import com.xsdq.polaris.common.response.Response;
import com.xsdq.polaris.console.audit.AuditOperation;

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
public class OpeningStockController {
    private final OpeningStockAppService service;

    public OpeningStockController(OpeningStockAppService service) {
        this.service = service;
    }

    @AuditOperation(ignore = {"file"})
    @PostMapping("/preview")
    public Response<List<OpeningPreviewDTO>> preview(@RequestParam("file") MultipartFile file)
            throws IOException {
        return Response.ok(service.preview(WorkbookUpload.read(file)));
    }

    @AuditOperation(ignore = {"rows"})
    @PostMapping("/opening")
    public Response<Void> opening(@RequestBody List<OpeningStockCommand> rows) {
        service.opening(rows);
        return Response.ok();
    }
}
