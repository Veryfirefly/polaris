package com.xsdq.polaris.infrastructure.persistence.assembler;

import com.xsdq.polaris.application.product.dto.product.ProductItemDTO;
import com.xsdq.polaris.domain.product.model.product.Product.SpuId;
import com.xsdq.polaris.domain.product.model.product.Product.Strategy;
import com.xsdq.polaris.domain.product.model.product.Product.Unit;
import com.xsdq.polaris.domain.product.model.product.Product.Variant;
import com.xsdq.polaris.domain.product.model.product.SkuId;
import com.xsdq.polaris.domain.product.repository.CatalogRepository.Item;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.Barcode;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.Pack;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.Row;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

public final class CatalogItemAssembler {
    private CatalogItemAssembler() {}

    public static List<ProductItemDTO> toDTOs(
            List<Barcode> codes, List<Pack> packs, List<Row> rows) {
        var units =
                unitsBySku(
                        codes,
                        packs,
                        (pack, barcodes) ->
                                new ProductItemDTO.Unit(
                                        pack.name(), pack.factor(), pack.price(), barcodes));
        return rows.stream()
                .map(
                        row ->
                                new ProductItemDTO(
                                        row.id(),
                                        row.spuId(),
                                        row.code(),
                                        row.spec(),
                                        row.strategy(),
                                        row.fractional(),
                                        row.trackMaterial(),
                                        row.threshold(),
                                        row.warrantyMonths(),
                                        row.certificate(),
                                        row.enabled(),
                                        row.version(),
                                        units.get(row.id())))
                .toList();
    }

    public static List<Item> toDomain(
            SpuId id, List<Barcode> codes, List<Pack> packs, List<Row> rows) {
        var units =
                unitsBySku(
                        codes,
                        packs,
                        (pack, barcodes) ->
                                new Unit(pack.name(), pack.factor(), pack.price(), barcodes));
        return rows.stream()
                .map(
                        row -> {
                            var strategy =
                                    row.strategy() == null
                                            ? null
                                            : Strategy.valueOf(row.strategy());
                            var variant =
                                    new Variant(
                                            id,
                                            row.spec(),
                                            strategy,
                                            row.fractional(),
                                            row.trackMaterial(),
                                            row.threshold(),
                                            row.warrantyMonths(),
                                            row.certificate(),
                                            row.enabled(),
                                            units.get(row.id()));
                            return new Item(
                                    new SkuId(row.id()), row.code(), variant, row.version());
                        })
                .toList();
    }

    // 保留 Mapper 返回的顺序，基础单位必须排在包装单位之前。
    private static <T> Map<Long, List<T>> unitsBySku(
            List<Barcode> codes, List<Pack> packs, BiFunction<Pack, List<String>, T> assemble) {
        var byUnit =
                codes.stream()
                        .collect(
                                Collectors.groupingBy(
                                        Barcode::unitId,
                                        Collectors.mapping(Barcode::code, Collectors.toList())));
        Map<Long, List<T>> bySku = new HashMap<>();
        for (var pack : packs) {
            var unit = assemble.apply(pack, byUnit.getOrDefault(pack.id(), List.of()));
            bySku.computeIfAbsent(pack.skuId(), ignored -> new ArrayList<>()).add(unit);
        }
        return bySku;
    }
}
