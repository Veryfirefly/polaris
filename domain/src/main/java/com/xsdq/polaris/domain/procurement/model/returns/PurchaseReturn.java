package com.xsdq.polaris.domain.procurement.model.returns;

import static com.xsdq.polaris.common.validation.Preconditions.require;
import static com.xsdq.polaris.common.validation.Preconditions.text;

import java.math.BigDecimal;

public record PurchaseReturn(BigDecimal agreed, BigDecimal paid, boolean closed) {
    public PurchaseReturn {
        require(agreed != null && agreed.signum() >= 0, "退款金额不能为负");
    }

    public PurchaseReturn settle(BigDecimal amount, String method, boolean finish, String reason) {
        require(!closed, "退货已经结清");
        require("REFUND".equals(method) || "CREDIT".equals(method), "结算方式错误");
        require(amount.signum() >= 0 && (finish || amount.signum() > 0), "请输入本次退款金额");
        var total = paid.add(amount);
        if (!finish) require(total.compareTo(agreed) < 0, "请同时确认结清");
        if (finish && total.compareTo(agreed) != 0) text(reason, 255);
        return new PurchaseReturn(agreed, total, finish);
    }
}
