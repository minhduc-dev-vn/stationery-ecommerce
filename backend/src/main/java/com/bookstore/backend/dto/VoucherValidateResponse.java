package com.bookstore.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoucherValidateResponse {
  private Boolean valid;
  private String voucherCode;
  private String voucherName;
  private String discountType;
  private Long discountValue;
  private Long maxDiscountAmount;
  private Long minOrderAmount;
  private Long subtotal;
  private Long discountAmount;
  private Long finalTotal;
  private String message;
}
