package com.xsdq.polaris.domain.identity.model.resource;

import java.util.Objects;

public record ResourceId(long value) {

  @Override
  public boolean equals(Object o) {
    if (o == null || getClass() != o.getClass()) return false;
    ResourceId that = (ResourceId) o;
    return value == that.value;
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(value);
  }

  public static ResourceId of(long id) {
    return new ResourceId(id);
  }
}
