package com.xsdq.polaris.common.response;

import java.util.List;

/**
 * 分页载荷: 分页元数据与记录一起放在响应信封的 {@code data} 中, 保持信封结构统一.
 *
 * @param records 当前页记录
 * @param page 当前页码(从1开始)
 * @param size 每页数量
 * @param total 记录总数
 * @author XiaoYu
 * @since 2026/8/11 15:27
 */
public record PageData<T>(List<T> records, int page, int size, long total) {
}
