package com.bookstore.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "vouchers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Voucher {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private String id;

  @Column(nullable = false, unique = true, length = 50)
  private String code;

  @Column(nullable = false, length = 120)
  private String name;

  @Column(columnDefinition = "TEXT")
  private String description;

  @Enumerated(EnumType.STRING)
  @Column(name = "discount_type", nullable = false, length = 20)
  private VoucherDiscountType discountType;

  @Column(name = "discount_value", nullable = false)
  private Long discountValue;

  @Builder.Default
  @Column(name = "min_order_amount", nullable = false)
  private Long minOrderAmount = 0L;

  @Column(name = "max_discount_amount")
  private Long maxDiscountAmount;

  @Column(name = "usage_limit", nullable = false)
  private Integer usageLimit;

  @Builder.Default
  @Column(name = "per_user_limit", nullable = false)
  private Integer perUserLimit = 1;

  @Builder.Default
  @Column(name = "used_count", nullable = false)
  private Integer usedCount = 0;

  @Column(name = "start_at", nullable = false)
  private LocalDateTime startAt;

  @Column(name = "end_at", nullable = false)
  private LocalDateTime endAt;

  @Builder.Default
  @Column(nullable = false)
  private Boolean active = Boolean.TRUE;

  @Builder.Default
  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  @Builder.Default
  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt = LocalDateTime.now();
}
