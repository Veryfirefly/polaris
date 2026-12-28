package com.xsdq.polaris.domain.identity.model.role;

public enum RoleStatus {
  DISABLED((short) 0),
  ENABLED((short) 1);

  private final short value;

  RoleStatus(short value) {
    this.value = value;
  }

  public short getValue() {
    return value;
  }

  public static RoleStatus of(short status) {
      for (RoleStatus roleStatus : values()) {
          if (roleStatus.getValue() == status)
              return roleStatus;
      }
      return null;
  }
}
