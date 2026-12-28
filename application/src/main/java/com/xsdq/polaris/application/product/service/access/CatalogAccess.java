package com.xsdq.polaris.application.product.service.access;

import static com.xsdq.polaris.common.validation.Preconditions.require;

import com.xsdq.polaris.application.product.dto.product.ProductFamilyDTO;
import com.xsdq.polaris.application.product.dto.product.ProductItemDTO;
import com.xsdq.polaris.application.product.port.ProductAccess;
import com.xsdq.polaris.common.errors.BizCode;
import com.xsdq.polaris.common.errors.BizException;
import com.xsdq.polaris.domain.product.model.product.Product;
import com.xsdq.polaris.domain.product.model.product.ProductProfile;
import com.xsdq.polaris.domain.product.repository.CatalogRepository;

import java.math.BigDecimal;
import java.util.Objects;

public final class CatalogAccess {
    private final ProductAccess access;

    public CatalogAccess(ProductAccess access) {
        this.access = access;
    }

    public void check(String action) {
        if (!access.has("biz:product:" + action))
            throw new BizException(BizCode.ACCESS_DENIED, "缺少商品操作权限 " + action);
    }

    public void family(
            ProductFamilyDTO family,
            CatalogRepository.Family old,
            ProductProfile next,
            ProductProfile previous) {
        if (old == null) {
            check("group");
            check("edit");
            check("price");
            return;
        }
        Product p = old.product();
        if (!Objects.equals(p.name(), family.name())
                || p.categoryId() != family.categoryId()
                || !Objects.equals(p.brandId(), family.brandId())
                || !Objects.equals(Objects.toString(p.strategy(), null), family.strategy())
                || !next.model().equals(previous.model())
                || !next.common().equals(previous.common())
                || !next.fields().equals(previous.fields())) check("group");
        if (!next.axes().equals(previous.axes())) check("edit");
    }

    public void item(ProductItemDTO input, CatalogRepository.Item old, boolean profileChanged) {
        if (old == null) {
            check("edit");
            check("price");
            return;
        }
        var v = old.variant();
        if (!Objects.equals(Objects.toString(v.strategy(), null), input.strategy())
                || profileChanged
                || v.fractional() != input.fractional()
                || v.trackMaterial() != input.trackMaterial()
                || different(v.threshold(), input.threshold())
                || v.warrantyMonths() != input.warrantyMonths()
                || v.certificate() != input.certificate()
                || v.enabled() != input.enabled()) check("edit");
        require(input.units() != null, "请填写单位");
        if (input.units().size() != v.units().size()) {
            check("edit");
            check("price");
        }
        for (int i = 0; i < Math.min(v.units().size(), input.units().size()); i++) {
            var a = v.units().get(i);
            var b = input.units().get(i);
            require(b != null, "缺少单位信息");
            if (!Objects.equals(a.name(), b.name()) || different(a.factor(), b.factor())) {
                check("edit");
                check("price");
            }
            if (!a.barcodes().equals(b.barcodes())) check("edit");
            if (different(a.price(), b.price())) check("price");
        }
    }

    private boolean different(BigDecimal a, BigDecimal b) {
        return a == null ? b != null : b == null || a.compareTo(b) != 0;
    }
}
