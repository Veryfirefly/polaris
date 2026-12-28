package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.inventory.command.count.StartStockCountCommand;
import com.xsdq.polaris.application.inventory.dto.ArrivalAllocationDTO;
import com.xsdq.polaris.application.inventory.dto.IncomingSupplyDTO;
import com.xsdq.polaris.application.inventory.dto.StockCountSnapshotDTO;
import com.xsdq.polaris.application.inventory.dto.StockFlowDTO;
import com.xsdq.polaris.domain.inventory.model.defect.Defect;
import com.xsdq.polaris.domain.inventory.model.reservation.Reservation;

import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Mapper
public interface InventoryMapper {
    List<Map<String, Object>> levels();

    List<Map<String, Object>> batches(@Param("costs") boolean costs);

    List<Map<String, Object>> rolls();

    List<Map<String, Object>> flows(@Param("costs") boolean costs);

    List<Map<String, Object>> reservations();

    List<Map<String, Object>> allocations();

    List<Map<String, Object>> notices(@Param("user") long user);

    List<Map<String, Object>> counts();

    List<Map<String, Object>> defects(@Param("costs") boolean costs);

    List<Map<String, Object>> defectSummary(@Param("costs") boolean costs);

    List<Map<String, Object>> losses(@Param("costs") boolean costs);

    int claim(
            @Param("code") String code,
            @Param("action") String action,
            @Param("ref") String ref,
            @Param("user") long user,
            @Param("reason") String reason);

    boolean used(@Param("code") String code);

    BigDecimal floating(@Param("sku") long sku);

    int saveHold(@Param("r") Reservation r);

    Reservation hold(@Param("id") long id);

    int changeHold(@Param("r") Reservation r);

    List<Long> due();

    List<Long> conflicts(
            @Param("sku") long sku, @Param("batch") Long batch, @Param("material") Long material);

    int notice(
            @Param("ref") String ref, @Param("user") long user, @Param("message") String message);

    IncomingSupplyDTO supply(@Param("line") long line);

    BigDecimal pending(@Param("line") Long line, @Param("reservation") Long reservation);

    int link(
            @Param("line") long line,
            @Param("hold") long hold,
            @Param("qty") BigDecimal qty,
            @Param("user") long user);

    List<ArrivalAllocationDTO> links(@Param("line") long line);

    int deliver(@Param("id") long id, @Param("qty") BigDecimal qty, @Param("close") boolean close);

    int unlink(@Param("hold") long hold);

    List<Long> buyers(@Param("hold") long hold);

    int countStart(@Param("c") StartStockCountCommand c, @Param("user") long user);

    StockCountSnapshotDTO snapshot(@Param("id") long id);

    int countFinish(
            @Param("id") long id,
            @Param("expected") BigDecimal expected,
            @Param("actual") BigDecimal actual,
            @Param("at") LocalDateTime at,
            @Param("reason") String reason,
            @Param("user") long user);

    BigDecimal delta(@Param("b") StockCountSnapshotDTO b, @Param("at") LocalDateTime at);

    LocalDateTime now();

    Defect defect(@Param("id") long id);

    boolean defectChanged(@Param("b") StockCountSnapshotDTO b);

    int defectStart(
            @Param("code") String code,
            @Param("d") Defect d,
            @Param("source") String source,
            @Param("ref") String ref,
            @Param("reason") String reason,
            @Param("user") long user);

    int defectUpdate(@Param("d") Defect d);

    int defectLog(
            @Param("id") long id,
            @Param("action") String action,
            @Param("qty") BigDecimal qty,
            @Param("amount") BigDecimal amount,
            @Param("reason") String reason,
            @Param("user") long user);

    StockFlowDTO flow(@Param("id") long id);

    int reverse(@Param("id") long id, @Param("code") String code);

    Long source(@Param("batchId") long batchId);

    List<Long> openingFlows(@Param("code") String code);

    boolean affected(@Param("batch") long batch, @Param("line") Long line);
}
