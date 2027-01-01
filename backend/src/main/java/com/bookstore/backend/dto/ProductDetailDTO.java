package com.bookstore.backend.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailDTO {
  private String id;
  private String name;
  private String slug;
  private String saleUnit;
  private String specification;
  private String description;
  private Long price;
  private Long discount;
  private Integer stock;
  private Integer status;
  private String createdAt;
  private BrandDTO brand;
  private CategoryDTO category;
  private List<ProductImageDTO> images;
}
