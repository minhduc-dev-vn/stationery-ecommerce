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
public class VoucherDTO {
  private String id;
  private String code;
  private String name;
  private String description;
  private String discountType;
  private Long discountValue;
  private Long minOrderAmount;
  private Long maxDiscountAmount;
  private Integer usageLimit;
  private Integer perUserLimit;
  private Integer usedCount;
  private Integer remainingCount;
  private LocalDateTime startAt;
  private LocalDateTime endAt;
  private Boolean active;
  private String status;
  private Boolean hasUsageHistory;
  private Long userUsedCount;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}
