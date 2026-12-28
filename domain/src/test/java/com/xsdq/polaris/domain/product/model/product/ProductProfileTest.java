package com.xsdq.polaris.domain.product.model.product;

import static com.xsdq.polaris.domain.product.model.product.ProductProfile.*;

import static org.junit.Assert.*;

import com.xsdq.polaris.domain.product.model.attribute.Attribute;
import com.xsdq.polaris.domain.product.model.attribute.Attribute.Option;
import com.xsdq.polaris.domain.product.model.attribute.Attribute.Type;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.*;

public class ProductProfileTest {
    private final Attribute length =
            new Attribute(
                    "length",
                    "线长",
                    Type.DECIMAL,
                    "m",
                    2,
                    BigDecimal.ZERO,
                    BigDecimal.TEN,
                    List.of(),
                    true);
    private final Field axis = new Field("length", true, null);
    private final Map<String, Attribute> library = Map.of("length", length);

    private Detail row(Long id, String value) {
        return new Detail(id, "", value == null ? Map.of() : Map.of("length", List.of(value)));
    }

    private ProductProfile multi(Detail... rows) {
        return new ProductProfile("", List.of(axis), Map.of(), List.of(rows));
    }

    private Attribute integer(BigDecimal min, BigDecimal max) {
        return new Attribute("holes", "孔数", Type.INTEGER, "", 0, min, max, List.of(), true);
    }

    @Test
    public void integerBoundsRejectFractionsOnlyWhenWritingDefinitions() {
        var historic = integer(new BigDecimal("-1.25"), BigDecimal.TEN);
        assertEquals(new BigDecimal("-1.25"), historic.min());
        assertEquals(
                "孔数的最小值必须为整数",
                assertThrows(IllegalArgumentException.class, historic::validateBounds)
                        .getMessage());
        var invalidMax = integer(null, new BigDecimal("1.000000000000000001"));
        assertEquals(
                "孔数的最大值必须为整数",
                assertThrows(IllegalArgumentException.class, invalidMax::validateBounds)
                        .getMessage());
        integer(null, null).validateBounds();
        integer(new BigDecimal("-10.000"), BigDecimal.ZERO).validateBounds();
        for (var type : List.of(Type.DECIMAL, Type.RANGE)) {
            new Attribute(
                            "length",
                            "线长",
                            type,
                            "m",
                            2,
                            null,
                            new BigDecimal("1.25"),
                            List.of(),
                            true)
                    .validateBounds();
        }
    }

    @Test
    public void rejectNewInvalidCustomBoundsButKeepUnchangedHistoricalDefinitionsReadable() {
        var field = new Field("holes", false, integer(null, new BigDecimal("3.6")));
        var profile = new ProductProfile("", List.of(field), Map.of(), List.of(row(null, null)));
        assertThrows(IllegalArgumentException.class, () -> profile.checked(Map.of(), null));
        assertEquals(profile, profile.checked(Map.of(), profile));
    }

    @Test
    public void canonicalNumbersAndRequiredAxes() {
        for (String invalid : List.of("-1", "11", "1.001", "1e99", ""))
            assertThrows(
                    IllegalArgumentException.class,
                    () -> multi(row(null, invalid)).checked(library, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> multi(row(null, "1.80"), row(null, "1.8")).checked(library, null));
        assertThrows(
                IllegalArgumentException.class,
                () -> multi(row(null, null)).checked(library, null));
        assertEquals("线长 1.8 m", multi(row(null, "1.8")).caption(row(null, "1.8"), library));
    }

    @Test
    public void upgradeAndConversionPreserveIdentity() {
        var single =
                new ProductProfile(
                        "",
                        List.of(new Field("length", false, null)),
                        Map.of("length", List.of("2")),
                        List.of(row(1L, null)));
        var next = multi(row(1L, "2"), row(null, "3")).checked(library, single);
        assertFalse(next.requiresCorrection(single, 1L));
        assertTrue(multi(row(1L, "3")).requiresCorrection(single, 1L));
        assertThrows(
                IllegalArgumentException.class, () -> multi(row(2L, "1")).checked(library, single));
        assertEquals(single, single.checked(library, multi(row(1L, "2"))));
        assertThrows(
                IllegalArgumentException.class, () -> single.checked(library, multi(row(1L, "3"))));
    }

    @Test
    public void stableEnumerationIdsAndRetiredOptions() {
        var options =
                new Attribute(
                        "color",
                        "颜色",
                        Type.MULTIPLE,
                        "",
                        0,
                        null,
                        null,
                        List.of(
                                new Option("a", "红", true),
                                new Option("b", "绿", true),
                                new Option("c", "白", false)),
                        true);
        assertEquals(List.of("a", "b"), options.normalize(List.of("b", "a"), List.of()));
        assertThrows(
                IllegalArgumentException.class, () -> options.normalize(List.of("c"), List.of()));
        assertEquals(List.of("c"), options.normalize(List.of("c"), List.of("c")));
        assertThrows(IllegalArgumentException.class, () -> length.checkReplacement(options, true));
    }

    @Test
    public void rangeValidationAndStrictPrices() {
        var range = new Attribute("temp", "温度", Type.RANGE, "℃", 1, null, null, List.of(), true);
        assertThrows(
                IllegalArgumentException.class,
                () -> range.normalize(List.of("100", "-20"), List.of()));
        assertEquals(List.of("-20", "100"), range.normalize(List.of("-20", "100"), List.of()));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Product.Unit("个", BigDecimal.ONE, BigDecimal.ZERO, List.of()));
    }

    @Test
    public void correctionPreservesSiblingAndRejectsDuplicatesAndNoOps() {
        var prior = multi(row(1L, "2"), row(2L, "3"));
        var original = prior.checked(library, prior);
        var updated = original.correctSpecification(row(1L, "5"), library);
        assertEquals(original.existing().get(2L), updated.existing().get(2L));
        assertNotEquals(original.existing().get(1L), updated.existing().get(1L));
        assertThrows(
                IllegalArgumentException.class,
                () -> original.correctSpecification(row(1L, "3"), library));
        assertThrows(
                IllegalArgumentException.class,
                () -> original.correctSpecification(row(1L, "2"), library));
    }
}
