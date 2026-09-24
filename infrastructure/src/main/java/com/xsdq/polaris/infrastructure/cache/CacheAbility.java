package com.xsdq.polaris.infrastructure.cache;

import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 *
 * @author XiaoYu
 * @since 2026/9/11 11:33
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.CLASS, property = "@class")
public interface CacheAbility extends Serializable {
}
