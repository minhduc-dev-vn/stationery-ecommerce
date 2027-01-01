package com.bookstore.backend.security;

import java.util.Arrays;

public enum UserRole {
  ADMIN(0),
  SALES_STAFF(1),
  WAREHOUSE_STAFF(2),
  CUSTOMER(3);

  private final int code;

  UserRole(int code) {
    this.code = code;
  }

  public int getCode() {
    return code;
  }

  public String getAuthority() {
    return "ROLE_" + name();
  }

  public static UserRole fromCode(Integer code) {
    if (code == null) {
      throw new IllegalArgumentException("Vai trò người dùng không được để trống");
    }
    return Arrays.stream(values())
        .filter(role -> role.code == code)
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Vai trò người dùng không hợp lệ"));
  }

  public static boolean isValidCode(Integer code) {
    if (code == null) {
      return false;
    }
    return Arrays.stream(values()).anyMatch(role -> role.code == code);
  }
}
