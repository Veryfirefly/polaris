package com.xsdq.polaris.infrastructure.mapper;

import com.xsdq.polaris.application.product.dto.product.SpecificationImpactDTO;

import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ProfileMapper {
    record Document(String reference, String payload, int version) {}

    int lockCatalog();

    List<Document> attributes();

    List<Document> templates();

    List<Document> profiles();

    String profile(long id);

    List<SpecificationImpactDTO> usage(@Param("spuId") Long spuId);

    int insertAttribute(@Param("doc") Document doc, @Param("name") String name);

    int updateAttribute(@Param("doc") Document doc, @Param("name") String name);

    int insertTemplate(Document doc);

    int updateTemplate(Document doc);

    void saveProfile(@Param("id") long id, @Param("data") String data);

    void correct(
            @Param("id") long id,
            @Param("before") String before,
            @Param("after") String after,
            @Param("reason") String reason,
            @Param("operator") long operator);
}
