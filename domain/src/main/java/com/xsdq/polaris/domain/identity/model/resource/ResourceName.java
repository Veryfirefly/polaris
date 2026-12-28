package com.xsdq.polaris.domain.identity.model.resource;

import com.xsdq.polaris.common.annotation.Untested;

import java.util.Objects;
import java.util.regex.Pattern;

public record ResourceName(String name) {

  @Untested
  private static final Pattern NAME_REGEX = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_-]{0,63}$");

  public ResourceName {
    if (name == null || name.isBlank()) throw new IllegalArgumentException("菜单名称不能为空");
    if (!NAME_REGEX.matcher(name).matches())
      throw new IllegalArgumentException("标识须以英文字母开头，仅支持字母、数字、下划线和连字符，最多64位");
  }

  @Override
  public boolean equals(Object o) {
    if (o == null || getClass() != o.getClass()) return false;
    ResourceName that = (ResourceName) o;
    return Objects.equals(name, that.name);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(name);
  }

  public static ResourceName of(String name) {
      return new ResourceName(name);
  }
}
