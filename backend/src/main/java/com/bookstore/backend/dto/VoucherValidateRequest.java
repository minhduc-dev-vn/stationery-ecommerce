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
public class VoucherValidateRequest {
  private String voucherCode;
  private String paymethod;
  private List<CreateOrderItemRequest> items;
}
