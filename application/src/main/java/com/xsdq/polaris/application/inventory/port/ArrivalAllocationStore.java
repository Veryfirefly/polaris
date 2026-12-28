package com.xsdq.polaris.application.inventory.port;

import com.xsdq.polaris.application.inventory.dto.ArrivalAllocationDTO;

import java.math.BigDecimal;
import java.util.List;

public interface ArrivalAllocationStore {
    BigDecimal pending(Long line, Long reservation);

    int link(long line, long hold, BigDecimal qty, long user);

    List<ArrivalAllocationDTO> links(long line);

    int deliver(long id, BigDecimal qty, boolean close);

    int unlink(long hold);
}
