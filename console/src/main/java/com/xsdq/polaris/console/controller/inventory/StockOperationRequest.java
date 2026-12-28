package com.xsdq.polaris.console.controller.inventory;

import com.xsdq.polaris.application.inventory.command.defect.ReportDefectCommand;
import com.xsdq.polaris.application.inventory.command.defect.ResolveDefectCommand;
import com.xsdq.polaris.application.inventory.command.reservation.AllocateArrivalCommand;
import com.xsdq.polaris.application.inventory.command.reservation.ReleaseReservationCommand;
import com.xsdq.polaris.application.inventory.command.reservation.ReserveStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.CorrectStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.IssueStockCommand;
import com.xsdq.polaris.application.inventory.command.stock.ReverseStockCommand;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 保留原有请求字段，各接口只向应用层传递当前操作需要的值。 */
public record StockOperationRequest(
        String code,
        long skuId,
        Long batchId,
        Long materialId,
        BigDecimal qty,
        String referenceNo,
        String reason,
        Long reservationId,
        String businessType,
        LocalDateTime neededAt,
        LocalDateTime expiresAt,
        boolean paid,
        boolean cancel,
        Long orderLineId,
        BigDecimal unitCost,
        Long supplierId,
        String action,
        Long flowId) {

    IssueStockCommand toIssueStockCommand() {
        return new IssueStockCommand(
                code, skuId, batchId, materialId, qty, referenceNo, reason, reservationId);
    }

    ReserveStockCommand toReserveStockCommand() {
        return new ReserveStockCommand(
                code,
                skuId,
                batchId,
                materialId,
                qty,
                referenceNo,
                reason,
                businessType,
                neededAt,
                expiresAt,
                paid);
    }

    ReleaseReservationCommand toReleaseReservationCommand() {
        return new ReleaseReservationCommand(
                code, skuId, qty, reason, reservationId, expiresAt, cancel);
    }

    AllocateArrivalCommand toAllocateArrivalCommand() {
        return new AllocateArrivalCommand(code, skuId, qty, reason, reservationId, orderLineId);
    }

    ReportDefectCommand toReportDefectCommand() {
        return new ReportDefectCommand(
                code,
                skuId,
                batchId,
                materialId,
                qty,
                referenceNo,
                reason,
                unitCost,
                supplierId,
                action);
    }

    ResolveDefectCommand toResolveDefectCommand() {
        return new ResolveDefectCommand(code, skuId, reason, unitCost, supplierId, action);
    }

    CorrectStockCommand toCorrectStockCommand() {
        return new CorrectStockCommand(
                code, skuId, batchId, materialId, qty, reason, unitCost, action);
    }

    ReverseStockCommand toReverseStockCommand() {
        return new ReverseStockCommand(code, skuId, reason, flowId);
    }
}
