package com.bookstore.backend.integration;

import static org.hamcrest.Matchers.containsInAnyOrder;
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
import java.util.Map;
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
class CategoryIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper mapper;

  @Autowired private CategoryRepository categoryRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private BrandRepository brandRepository;

  private Category cat1;
  private Category cat2;

  @BeforeEach
  void setup() {
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    brandRepository.deleteAll();

    cat1 =
        categoryRepository.save(
            Category.builder()
                .name("Bút viết")
                .slug("but-viet")
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    cat2 =
        categoryRepository.save(
            Category.builder()
                .name("Sổ tay và giấy")
                .slug("so-tay-va-giay")
                .status(0)
                .createdAt(LocalDateTime.now())
                .build());

    categoryRepository.save(
        Category.builder()
            .name("Dụng cụ văn phòng")
            .slug("dung-cu-van-phong")
            .status(1)
            .createdAt(LocalDateTime.now())
            .build());
  }

  @Test
  void getAllCategories_shouldReturnPaged() throws Exception {
    mockMvc
        .perform(get("/api/category").param("page", "1").param("limit", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.categories").isArray())
        .andExpect(jsonPath("$.total").value(3));
  }

  @Test
  void getAllCategories1_shouldReturnAll() throws Exception {
    mockMvc
        .perform(get("/api/category/all"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath(
                "$[*].name",
                containsInAnyOrder("Bút viết", "Sổ tay và giấy", "Dụng cụ văn phòng")));
  }

  @Test
  void getCategoryById_found() throws Exception {
    mockMvc
        .perform(get("/api/category/" + cat1.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Bút viết"));
  }

  @Test
  void getCategoryById_notFound() throws Exception {
    mockMvc.perform(get("/api/category/xxx")).andExpect(status().isNotFound());
  }

  @Test
  void getActiveCategoriesWithActiveProducts_shouldReturnOnlyActiveOnes() throws Exception {
    Brand brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    productRepository.save(
        Product.builder()
            .name("Bút gel xanh 0,5 mm")
            .slug("but-gel-xanh-0-5-mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .price(10000L)
            .discount(1000L)
            .description("desc")
            .status(1)
            .stock(80)
            .category(cat1)
            .brand(brand)
            .createdAt(LocalDateTime.now())
            .build());

    mockMvc
        .perform(get("/api/category/active"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.categories[0].name").value("Bút viết"))
        .andExpect(jsonPath("$.categories.length()").value(1));
  }

  @Test
  void createCategory_success() throws Exception {
    Category newCat = Category.builder().name("Bìa hồ sơ").status(1).build();

    mockMvc
        .perform(
            post("/api/category")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(newCat)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.slug").value("bia-ho-so"));
  }

  @Test
  void createCategory_duplicateName_shouldFail400() throws Exception {
    Category dup = Category.builder().name("Bút viết").status(1).build();

    mockMvc
        .perform(
            post("/api/category")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(dup)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Tên danh mục đã tồn tại"));
  }

  @Test
  void updateCategory_success() throws Exception {
    Category updateData = Category.builder().name("Bút viết cao cấp").status(1).build();

    mockMvc
        .perform(
            put("/api/category/" + cat1.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(updateData)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Bút viết cao cấp"));
  }

  @Test
  void updateCategory_notFound() throws Exception {
    Category c = Category.builder().name("X").status(1).build();

    mockMvc
        .perform(
            put("/api/category/xxx")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(c)))
        .andExpect(status().isNotFound());
  }

  @Test
  void updateCategoryStatus_shouldHideProducts() throws Exception {
    Brand brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    Product product =
        productRepository.save(
            Product.builder()
                .name("Bút chì gỗ HB")
                .slug("but-chi-go-hb")
                .saleUnit("cây")
                .specification("1 bút, ruột HB")
                .price(5000L)
                .discount(0L)
                .description("desc")
                .status(1)
                .stock(60)
                .category(cat1)
                .brand(brand)
                .build());

    mockMvc
        .perform(
            patch("/api/category/status/" + cat1.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("status", 0))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(0));

    Product updated = productRepository.findById(product.getId()).orElseThrow();
    assert updated.getStatus() == 0;
  }

  @Test
  void deleteCategory_success() throws Exception {
    mockMvc
        .perform(delete("/api/category/" + cat2.getId()).with(csrf()))
        .andExpect(status().isNoContent());
  }

  @Test
  void deleteCategory_hasProducts_shouldReturn409() throws Exception {
    Brand brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    productRepository.save(
        Product.builder()
            .name("Bút gel xanh 0,5 mm")
            .slug("but-gel-xanh-0-5-mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .price(10000L)
            .discount(1000L)
            .description("desc")
            .status(1)
            .stock(10)
            .category(cat1)
            .brand(brand)
            .build());

    mockMvc
        .perform(delete("/api/category/" + cat1.getId()).with(csrf()))
        .andExpect(status().isConflict());
  }

  @Test
  void deleteCategory_notFound() throws Exception {
    mockMvc.perform(delete("/api/category/xxx").with(csrf())).andExpect(status().isNotFound());
  }
}
