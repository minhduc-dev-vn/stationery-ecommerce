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
public class OrderDetailDTO {
  private String productId;
  private String name;
  private String saleUnit;
  private String specification;
  private List<String> images;
  private Integer quantity;
  private Long price;
  private Long discount;
}
