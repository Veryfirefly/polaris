package com.xsdq.polaris.infrastructure.query;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.xsdq.polaris.application.product.dto.catalog.CatalogDTO;
import com.xsdq.polaris.application.product.port.CatalogReader;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper;
import com.xsdq.polaris.infrastructure.persistence.assembler.CatalogItemAssembler;

import org.springframework.stereotype.Repository;

import java.util.Base64;
import java.util.Set;

@Repository
public class CatalogReaderImpl implements CatalogReader {
    private final CatalogMapper db;

    public CatalogReaderImpl(CatalogMapper db) {
        this.db = db;
    }

    @Override
    public CatalogDTO read() {
        return new CatalogDTO(
                db.references(false, false),
                db.references(true, false),
                db.families(),
                CatalogItemAssembler.toDTOs(db.codes(null), db.units(null), db.items(null)));
    }

    @Override
    public String label(long id, boolean qr, String type) {
        require(Set.of("sku", "batch", "material").contains(type), "无效标签类型");
        String code = db.code(id, type);
        require(code != null, "商品不存在");
        try {
            var matrix =
                    new MultiFormatWriter()
                            .encode(
                                    code,
                                    qr ? BarcodeFormat.QR_CODE : BarcodeFormat.CODE_128,
                                    qr ? 210 : 320,
                                    qr ? 210 : 80);
            var image =
                    new java.awt.image.BufferedImage(
                            matrix.getWidth(),
                            matrix.getHeight(),
                            java.awt.image.BufferedImage.TYPE_BYTE_BINARY);
            for (int y = 0; y < matrix.getHeight(); y++)
                for (int x = 0; x < matrix.getWidth(); x++)
                    image.setRGB(x, y, matrix.get(x, y) ? 0 : 0xffffff);
            var data = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(image, "png", data);
            return "data:image/png;base64,"
                    + Base64.getEncoder().encodeToString(data.toByteArray());
        } catch (WriterException | java.io.IOException e) {
            throw new IllegalStateException("标签生成失败", e);
        }
    }
}
