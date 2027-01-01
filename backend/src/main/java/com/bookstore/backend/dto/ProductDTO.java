package com.bookstore.backend.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDTO {
  private String id;
  private String name;
  private String slug;
  private String saleUnit;
  private String specification;
  private long price;
  private long discount;
  private int stock;
  private int status;
  private String createdAt;
  private BrandDTO brand;
  private CategoryDTO category;
  private long totalSold;
  private List<ProductImageDTO> images;
}
