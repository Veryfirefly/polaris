package com.xsdq.polaris.common.response;

import java.util.List;

import com.xsdq.polaris.common.errors.BizCode;

/**
 * 分页响应: 分页元数据位于 {@link PageData} 中, 信封结构与其他接口保持一致.
 *
 * @author XiaoYu
 * @since 2026/8/11 15:27
 */
public class PageResponse<T> extends Response<PageData<T>> {

  public PageResponse(List<T> records, int page, int size, long total) {
    super(BizCode.SUCCESS.getValue(), BizCode.SUCCESS.getDescription(),
        new PageData<>(records, page, size, total));
  }

  public static <T> PageResponse<T> of(List<T> records, int page, int size, long total) {
    return new PageResponse<>(records, page, size, total);
  }

  public static <T> PageResponse<T> of(PageData<T> pageData) {
    return new PageResponse<>(pageData.records(), pageData.page(), pageData.size(), pageData.total());
  }
}
