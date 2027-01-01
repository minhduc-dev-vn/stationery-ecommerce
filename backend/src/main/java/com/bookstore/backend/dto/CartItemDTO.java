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
public class CartItemDTO {
  private String id;
  private String productId;
  private String name;
  private String saleUnit;
  private String specification;
  private String slug;
  private List<String> images;
  private long price;
  private long discount;
  private int stock;
  private int quantity;
}
