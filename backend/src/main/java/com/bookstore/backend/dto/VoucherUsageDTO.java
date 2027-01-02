package com.bookstore.backend.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoucherUsageDTO {
  private String id;
  private String voucherId;
  private String voucherCode;
  private String orderId;
  private String orderCode;
  private String userId;
  private String userEmail;
  private String userFullname;
  private Long discountAmount;
  private String status;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}
