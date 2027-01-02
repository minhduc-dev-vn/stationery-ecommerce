package com.bookstore.backend.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateStockRequest {
  private Integer stock;

  @JsonSetter("stock")
  public void setStockFromJson(JsonNode node) {
    if (node == null || node.isNull()) {
      this.stock = null;
      return;
    }
    if (!node.isIntegralNumber()) {
      throw new IllegalArgumentException("Số lượng tồn kho phải là số nguyên không âm");
    }
    long value = node.asLong();
    if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
      throw new IllegalArgumentException("Số lượng tồn kho vượt quá giới hạn cho phép");
    }
    this.stock = (int) value;
  }
}
