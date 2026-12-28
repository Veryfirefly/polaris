package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.domain.inventory.model.batch.Batch;
import com.xsdq.polaris.domain.inventory.repository.StockRepository.*;
import com.xsdq.polaris.infrastructure.mapper.CatalogMapper.Key;
import com.xsdq.polaris.infrastructure.persistence.StockRow;
import com.xsdq.polaris.infrastructure.persistence.StockRow.Policy;

import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.*;

@Mapper
public interface StockMapper {
    Policy lock(@Param("id") long id);

    String blocked(@Param("id") long id);

    BigDecimal factor(@Param("id") long id, @Param("name") String name);

    List<StockRow> batches(@Param("id") long id);

    StockRow batch(@Param("id") long id);

    List<Material> materials(@Param("id") long id);

    int material(@Param("m") Material m);

    int receive(
            @Param("b") Batch b,
            @Param("s") Source s,
            @Param("code") String code,
            @Param("key") Key key);

    int roll(@Param("id") long id, @Param("code") String code, @Param("qty") BigDecimal qty);

    int flow(
            @Param("id") long id,
            @Param("material") Long material,
            @Param("qty") BigDecimal qty,
            @Param("cost") BigDecimal cost,
            @Param("balance") BigDecimal balance,
            @Param("e") Event e);

    int change(@Param("b") Batch b);
}
