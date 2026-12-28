package com.xsdq.polaris.application.product.service.attribute;

import static org.junit.Assert.*;

import com.xsdq.polaris.application.product.command.attribute.SaveAttributeCommand;
import com.xsdq.polaris.application.product.service.access.CatalogAccess;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

public class AttributeAppServiceTest {
    @Test
    public void rejectFractionalIntegerBoundsBeforeLockingCatalog() {
        var service = new AttributeAppService(null, null, new CatalogAccess(code -> true));
        for (int version : List.of(0, 1)) {
            var input =
                    new SaveAttributeCommand(
                            "holes",
                            "孔数",
                            "INTEGER",
                            "",
                            0,
                            null,
                            new BigDecimal("3.6"),
                            List.of(),
                            true,
                            version);
            var error = assertThrows(IllegalArgumentException.class, () -> service.define(input));
            assertEquals("孔数的最大值必须为整数", error.getMessage());
        }
    }
}
