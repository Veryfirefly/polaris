package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.product.dto.catalog.CatalogReferenceDTO;
import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;

import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Mapper
public interface CatalogMapper {
    class Key {
        public Long id;
    }

    record SkuCode(long id, String code) {}

    List<SkuCode> skuCodes(@Param("codes") Set<String> codes);

    record Row(
            long id,
            long spuId,
            String code,
            String spec,
            String strategy,
            boolean fractional,
            boolean trackMaterial,
            BigDecimal threshold,
            int warrantyMonths,
            boolean certificate,
            boolean enabled,
            int version) {}

    record Pack(
            long id,
            long skuId,
            String name,
            BigDecimal factor,
            BigDecimal price,
            boolean baseUnit) {}

    record Barcode(long id, long unitId, String code) {}

    List<CatalogReferenceDTO> references(
            @Param("brand") boolean brand, @Param("lock") boolean lock);

    List<ProductFamilyDTO> families();

    ProductFamilyDTO lock(long id);

    List<Row> items(@Param("spuId") Long spuId);

    List<Pack> units(@Param("spuId") Long spuId);

    List<Barcode> codes(@Param("spuId") Long spuId);

    String code(@Param("id") long id, @Param("type") String type);

    int addReference(@Param("r") CatalogRepository.Reference r, @Param("key") Key key);

    int changeReference(CatalogRepository.Reference r);

    int addFamily(@Param("f") CatalogRepository.Family f, @Param("key") Key key);

    int editFamily(CatalogRepository.Family f);

    int addItem(@Param("i") CatalogRepository.Item i, @Param("key") Key key);

    int editItem(CatalogRepository.Item i);

    int addUnit(@Param("u") Pack unit, @Param("key") Key key);

    int editUnit(Pack unit);

    int addCode(@Param("unitId") long unitId, @Param("code") String code);

    int archiveCode(@Param("id") long id, @Param("operator") long operator);

    int archiveUnit(@Param("id") long id, @Param("operator") long operator);
}
