package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
class BrandIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper mapper;

  @Autowired private BrandRepository brandRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private CategoryRepository categoryRepository;

  private Brand brand1;

  @BeforeEach
  void setup() {
    productRepository.deleteAll();
    brandRepository.deleteAll();

    brand1 =
        brandRepository.save(
            Brand.builder().name("Nét Mực").slug("net-muc").createdAt(LocalDateTime.now()).build());
  }

  @Test
  void getAllBrands_shouldReturnPaged() throws Exception {
    brandRepository.save(
        Brand.builder().name("Nếp Giấy").slug("nep-giay").createdAt(LocalDateTime.now()).build());

    mockMvc
        .perform(get("/api/brand").param("page", "1").param("limit", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.brands").isArray())
        .andExpect(jsonPath("$.total").value(2));
  }

  @Test
  void getAllBrands1_shouldReturnList() throws Exception {
    mockMvc
        .perform(get("/api/brand/all"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray())
        .andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void getBrandById_shouldReturnBrand() throws Exception {
    mockMvc
        .perform(get("/api/brand/{id}", brand1.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Nét Mực"));
  }

  @Test
  void getBrandById_notFound() throws Exception {
    mockMvc.perform(get("/api/brand/{id}", "unknown")).andExpect(status().isNotFound());
  }

  @Test
  void createBrand_shouldCreateSuccessfully() throws Exception {
    Brand payload = Brand.builder().name("Bàn Gọn").build();

    mockMvc
        .perform(
            post("/api/brand")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.slug").value("ban-gon"));

    assertThat(brandRepository.findByName("Bàn Gọn")).isPresent();
  }

  @Test
  void createBrand_duplicateName_shouldReturn400() throws Exception {
    Brand payload = Brand.builder().name("Nét Mực").build();

    mockMvc
        .perform(
            post("/api/brand")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void updateBrand_shouldUpdateSuccessfully() throws Exception {
    Brand payload = Brand.builder().name("Nét Mực Pro").build();

    mockMvc
        .perform(
            put("/api/brand/{id}", brand1.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.slug").value("net-muc-pro"));

    Brand updated = brandRepository.findById(brand1.getId()).orElseThrow();
    assertThat(updated.getName()).isEqualTo("Nét Mực Pro");
  }

  @Test
  void updateBrand_duplicateName_shouldReturn400() throws Exception {
    brandRepository.save(Brand.builder().name("Nếp Giấy").slug("nep-giay").build());

    Brand payload = Brand.builder().name("Nếp Giấy").build();

    mockMvc
        .perform(
            put("/api/brand/{id}", brand1.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void updateBrand_notFound_shouldReturn404() throws Exception {
    Brand payload = Brand.builder().name("ABC").build();

    mockMvc
        .perform(
            put("/api/brand/{id}", "unknown")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isNotFound());
  }

  @Test
  void deleteBrand_shouldDeleteSuccessfully() throws Exception {
    mockMvc
        .perform(delete("/api/brand/{id}", brand1.getId()).with(csrf()))
        .andExpect(status().isNoContent());

    assertThat(brandRepository.findById(brand1.getId())).isNotPresent();
  }

  @Test
  void deleteBrand_withLinkedProducts_shouldReturn409() throws Exception {
    Category category =
        categoryRepository.save(
            Category.builder().name("Bút viết").slug("but-viet").status(1).build());

    productRepository.save(
        Product.builder()
            .name("Bút gel xanh 0,5 mm")
            .slug("but-gel-xanh-0-5-mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .description("test product")
            .price(10000L)
            .discount(1000L)
            .status(1)
            .stock(80)
            .brand(brand1)
            .category(category)
            .build());

    mockMvc
        .perform(delete("/api/brand/{id}", brand1.getId()).with(csrf()))
        .andExpect(status().isConflict());
  }
}
