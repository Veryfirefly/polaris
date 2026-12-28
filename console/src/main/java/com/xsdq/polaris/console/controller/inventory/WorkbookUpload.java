package com.xsdq.polaris.console.controller.inventory;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

final class WorkbookUpload {
    private WorkbookUpload() {}

    static byte[] read(MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > 1024 * 1024)
            throw new IllegalArgumentException("请上传 1 MB 以内的 xlsx 文件");
        return file.getBytes();
    }
}
