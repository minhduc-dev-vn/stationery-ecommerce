package com.bookstore.backend.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderRequest {
  private String fullname;
  private String phone;
  private String speaddress;
  private String city;
  private String ward;
  private String paymethod;
  private String voucherCode;
  private Long expectedTotal;
  private List<CreateOrderItemRequest> items;
}
