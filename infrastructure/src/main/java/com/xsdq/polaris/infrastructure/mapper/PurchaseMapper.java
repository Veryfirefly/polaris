package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.procurement.command.AdjustPurchaseCostCommand;
import com.xsdq.polaris.application.procurement.command.PurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.command.SavePurchasePartnerCommand;
import com.xsdq.polaris.application.procurement.command.settlement.SettlePurchaseReturnCommand;
import com.xsdq.polaris.application.procurement.dto.PendingOrderLineDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseBalanceDTO;
import com.xsdq.polaris.application.procurement.dto.PurchaseLineDTO;
import com.xsdq.polaris.application.procurement.dto.ReceivedLineDTO;
import com.xsdq.polaris.domain.procurement.model.order.PurchaseOrder;
import com.xsdq.polaris.domain.procurement.model.receipt.Receipt;
import com.xsdq.polaris.domain.procurement.model.returns.PurchaseReturn;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.Key;

import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.*;

@Mapper
public interface PurchaseMapper {
    List<Map<String, Object>> suppliers();

    List<Map<String, Object>> channels();

    List<Map<String, Object>> orders();

    List<Map<String, Object>> lines();

    List<Map<String, Object>> demands();

    List<ReceivedLineDTO> received(@Param("id") long id);

    int restoreLine(@Param("id") long id, @Param("qty") BigDecimal qty);

    int updatePartner(
            @Param("p") SavePurchasePartnerCommand p, @Param("supplier") boolean supplier);

    List<Map<String, Object>> receipts();

    List<Map<String, Object>> batches();

    List<Map<String, Object>> returns();

    List<Map<String, Object>> payments();

    List<Map<String, Object>> adjustments();

    int partner(
            @Param("p") SavePurchasePartnerCommand p,
            @Param("supplier") boolean supplier,
            @Param("key") Key key);

    boolean available(@Param("s") long s, @Param("c") long c);

    PurchaseBalanceDTO lock(@Param("id") long id);

    List<PendingOrderLineDTO> pending(@Param("id") long id);

    int insertOrder(@Param("o") PurchaseOrder o, @Param("user") long user, @Param("key") Key key);

    int insertLine(@Param("id") long id, @Param("l") PurchaseOrder.Line l);

    int progress(@Param("id") long id, @Param("o") PurchaseOrder o, @Param("reason") String reason);

    int receiveLine(@Param("id") long id, @Param("qty") BigDecimal qty);

    int receipt(
            @Param("r") Receipt r,
            @Param("id") Long id,
            @Param("user") long user,
            @Param("key") Key key);

    int entry(
            @Param("id") long id,
            @Param("e") Receipt.Entry e,
            @Param("d") PurchaseLineDTO d,
            @Param("cost") BigDecimal cost,
            @Param("key") Key key);

    int returned(
            @Param("r") PurchaseReturnCommand r,
            @Param("cost") BigDecimal cost,
            @Param("user") long user);

    PurchaseReturn lockReturn(@Param("id") long id);

    int payment(@Param("p") SettlePurchaseReturnCommand p, @Param("user") long user);

    int settle(@Param("id") long id, @Param("result") PurchaseReturn result);

    int adjust(
            @Param("a") AdjustPurchaseCostCommand a,
            @Param("diff") BigDecimal diff,
            @Param("user") long user);
}
