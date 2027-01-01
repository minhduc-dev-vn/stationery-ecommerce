package com.bookstore.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {
  private String id;
  private String fullname;
  private String email;
  private Integer role; // 0 = ADMIN, 1 = SALES_STAFF, 2 = WAREHOUSE_STAFF, 3 = CUSTOMER

  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private String password;

  private Integer status;
}
