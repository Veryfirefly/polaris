package com.xsdq.polaris.console.controller.inventory;

import static org.junit.Assert.*;

import org.junit.Test;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.lang.reflect.Proxy;

public class WorkbookUploadTest {
    @Test
    public void emptyAndOversizedFilesAreRejectedBeforeReadingBytes() throws IOException {
        int limit = 1024 * 1024;
        for (int size : new int[] {0, limit + 1}) {
            var failure =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> WorkbookUpload.read(file(size, false)));
            assertEquals("请上传 1 MB 以内的 xlsx 文件", failure.getMessage());
        }
        assertEquals(limit, WorkbookUpload.read(file(limit, true)).length);
    }

    private MultipartFile file(int size, boolean readable) {
        return (MultipartFile)
                Proxy.newProxyInstance(
                        MultipartFile.class.getClassLoader(),
                        new Class<?>[] {MultipartFile.class},
                        (proxy, method, args) ->
                                switch (method.getName()) {
                                    case "isEmpty" -> size == 0;
                                    case "getSize" -> (long) size;
                                    case "getBytes" -> {
                                        assertTrue(readable);
                                        yield new byte[size];
                                    }
                                    default -> throw new AssertionError(method);
                                });
    }
}
