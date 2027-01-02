package com.bookstore.backend.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.dto.BrandDTO;
import com.bookstore.backend.dto.CategoryDTO;
import com.bookstore.backend.dto.ProductDTO;
import com.bookstore.backend.dto.ProductDetailDTO;
import com.bookstore.backend.dto.ProductImageDTO;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@ActiveProfiles("test")
@WebMvcTest(ProductController.class)
class ProductControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private ProductService productService;

  private ProductDTO productDTO;
  private ProductDetailDTO productDetailDTO;
  private ObjectMapper mapper;

  @BeforeEach
  void setup() {
    mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());

    BrandDTO brand = new BrandDTO("br1", "Nét Mực", "net-muc");
    CategoryDTO category = new CategoryDTO("cat1", "Bút viết", "but-viet");
    ProductImageDTO image =
        new ProductImageDTO("img1", "/uploads/products/p1/product.webp", "2026-01-01T00:00:00");

    productDTO =
        new ProductDTO(
            "p1",
            "Bút gel xanh 0,5 mm",
            "but-gel-xanh-0-5-mm",
            "cây",
            "1 bút bấm, mực xanh",
            10000L,
            1000L,
            80,
            1,
            "2026-01-01T00:00:00",
            brand,
            category,
            15L,
            List.of(image));

    productDetailDTO =
        new ProductDetailDTO(
            "p1",
            "Bút gel xanh 0,5 mm",
            "but-gel-xanh-0-5-mm",
            "cây",
            "1 bút bấm, mực xanh",
            "Bút gel viết êm",
            10000L,
            1000L,
            80,
            1,
            "2026-01-01T00:00:00",
            brand,
            category,
            List.of(image));
  }

  @Test
  @WithMockUser
  void getAllProducts_shouldReturnProducts() throws Exception {
    Page<ProductDTO> page = new PageImpl<>(List.of(productDTO));
    Mockito.when(productService.getAllProducts(1, 12, null, null)).thenReturn(page);

    mockMvc
        .perform(get("/api/product").param("page", "1").param("limit", "12"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.products[0].name").value("Bút gel xanh 0,5 mm"))
        .andExpect(jsonPath("$.products[0].saleUnit").value("cây"));
  }

  @Test
  @WithMockUser
  void getAllActiveProducts_shouldReturnProducts() throws Exception {
    Page<ProductDTO> page = new PageImpl<>(List.of(productDTO));
    Mockito.when(productService.getAllActiveProducts(1, null, null, null, null)).thenReturn(page);

    mockMvc
        .perform(get("/api/product/active").param("page", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.products[0].slug").value("but-gel-xanh-0-5-mm"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  @WithMockUser
  void getDiscountedActiveProducts_shouldReturnProducts() throws Exception {
    Page<ProductDTO> page = new PageImpl<>(List.of(productDTO));
    Mockito.when(productService.getDiscountedActiveProducts(1, null, null, null, null))
        .thenReturn(page);

    mockMvc
        .perform(get("/api/product/active/discount"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.products[0].discount").value(1000));
  }

  @Test
  @WithMockUser
  void getActiveProductsByCategory_shouldReturnProducts() throws Exception {
    Page<ProductDTO> page = new PageImpl<>(List.of(productDTO));
    Mockito.when(productService.getActiveProductsByCategory("but-viet", 1, null, null, null, null))
        .thenReturn(page);

    mockMvc
        .perform(get("/api/product/active/category/{slug}", "but-viet"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.products[0].category.slug").value("but-viet"));
  }

  @Test
  @WithMockUser
  void getBySlug_shouldReturnDetail() throws Exception {
    Mockito.when(productService.getProductBySlug("but-gel-xanh-0-5-mm"))
        .thenReturn(productDetailDTO);

    mockMvc
        .perform(get("/api/product/slug/{slug}", "but-gel-xanh-0-5-mm"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.description").value("Bút gel viết êm"))
        .andExpect(jsonPath("$.specification").value("1 bút bấm, mực xanh"));
  }

  @Test
  @WithMockUser
  void getBestsellerProducts() throws Exception {
    Mockito.when(productService.getAllProductsByTotalSold()).thenReturn(List.of(productDTO));

    mockMvc
        .perform(get("/api/product/bestseller"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.products[0].id").value("p1"));
  }

  @Test
  @WithMockUser
  void getProductById_shouldReturnDetail() throws Exception {
    Mockito.when(productService.getProductById("p1")).thenReturn(productDetailDTO);

    mockMvc
        .perform(get("/api/product/{id}", "p1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.slug").value("but-gel-xanh-0-5-mm"));
  }

  @Test
  @WithMockUser(roles = "WAREHOUSE_STAFF")
  void updateStock_shouldReturnUpdatedStock() throws Exception {
    Mockito.when(productService.updateProductStock("p1", 120))
        .thenReturn(Product.builder().id("p1").stock(120).build());

    mockMvc
        .perform(
            patch("/api/product/stock/{id}", "p1")
                .with(csrf())
                .contentType("application/json")
                .content("{\"stock\":120}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("p1"))
        .andExpect(jsonPath("$.stock").value(120));
  }

  @Test
  @WithMockUser(roles = "WAREHOUSE_STAFF")
  void updateStock_decimalValue_shouldReturn400() throws Exception {
    mockMvc
        .perform(
            patch("/api/product/stock/{id}", "p1")
                .with(csrf())
                .contentType("application/json")
                .content("{\"stock\":12.5}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser
  void updateStatus_shouldReturnUpdatedStatus() throws Exception {
    Mockito.when(productService.updateProductStatus("p1", 0))
        .thenReturn(Product.builder().id("p1").status(0).build());

    mockMvc
        .perform(
            patch("/api/product/status/{id}", "p1")
                .with(csrf())
                .contentType("application/json")
                .content("{\"status\":0}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(0));
  }

  @Test
  @WithMockUser
  void deleteProduct_shouldReturnNoContent() throws Exception {
    Mockito.doNothing().when(productService).deleteProduct("p1");

    mockMvc
        .perform(delete("/api/product/{id}", "p1").with(csrf()))
        .andExpect(status().isNoContent());
  }

  @Test
  @WithMockUser
  void deleteImage_shouldReturnNoContent() throws Exception {
    Mockito.doNothing().when(productService).deleteProductImage("img1", "p1");

    mockMvc
        .perform(delete("/api/product/image/{id}", "img1").param("productId", "p1").with(csrf()))
        .andExpect(status().isNoContent());
  }

  @Test
  @WithMockUser
  void deleteImage_missingProductId_shouldReturn400() throws Exception {
    mockMvc
        .perform(delete("/api/product/image/{id}", "img1").with(csrf()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Mã sản phẩm không được để trống"));
  }

  @Test
  @WithMockUser
  void deleteImage_blankProductId_shouldReturn400() throws Exception {
    mockMvc
        .perform(delete("/api/product/image/{id}", "img1").param("productId", "   ").with(csrf()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Mã sản phẩm không được để trống"));
  }

  @Test
  @WithMockUser
  void createProduct_withMultipart_shouldReturnOk() throws Exception {
    String json = mapper.writeValueAsString(productDetailDTO);

    MockMultipartFile productPart =
        new MockMultipartFile("product", "", "application/json", json.getBytes());
    MockMultipartFile imagePart =
        new MockMultipartFile("files", "test.webp", "image/webp", "fake".getBytes());

    Mockito.when(productService.createProduct(Mockito.any(), Mockito.any()))
        .thenReturn(productDetailDTO);

    mockMvc
        .perform(multipart("/api/product").file(productPart).file(imagePart).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("p1"));
  }

  @Test
  @WithMockUser
  void updateProduct_shouldReturnUpdated() throws Exception {
    String json = mapper.writeValueAsString(productDetailDTO);

    MockMultipartFile productPart =
        new MockMultipartFile("product", "", "application/json", json.getBytes());

    Mockito.when(productService.updateProduct(Mockito.eq("p1"), Mockito.any(), Mockito.any()))
        .thenReturn(productDetailDTO);

    mockMvc
        .perform(
            multipart("/api/product/{id}", "p1")
                .file(productPart)
                .with(csrf())
                .with(
                    r -> {
                      r.setMethod("PUT");
                      return r;
                    }))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("p1"));
  }

  @Test
  @WithMockUser
  void updateImages_shouldReturnNoContent() throws Exception {
    MockMultipartFile imagePart =
        new MockMultipartFile("files", "new.webp", "image/webp", "123".getBytes());

    Mockito.doNothing()
        .when(productService)
        .updateProductImages(Mockito.any(), Mockito.any(), Mockito.eq("p1"));

    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(imagePart)
                .param("oldImageIds", "img1")
                .param("productId", "p1")
                .with(csrf())
                .with(
                    request -> {
                      request.setMethod("PUT");
                      return request;
                    }))
        .andExpect(status().isNoContent());
  }

  @Test
  @WithMockUser
  void updateImages_missingProductId_shouldReturn400() throws Exception {
    MockMultipartFile imagePart =
        new MockMultipartFile("files", "new.webp", "image/webp", "123".getBytes());

    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(imagePart)
                .param("oldImageIds", "img1")
                .with(csrf())
                .with(
                    request -> {
                      request.setMethod("PUT");
                      return request;
                    }))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Mã sản phẩm không được để trống"));
  }

  @Test
  @WithMockUser
  void updateImages_blankProductId_shouldReturn400() throws Exception {
    MockMultipartFile imagePart =
        new MockMultipartFile("files", "new.webp", "image/webp", "123".getBytes());

    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(imagePart)
                .param("oldImageIds", "img1")
                .param("productId", "   ")
                .with(csrf())
                .with(
                    request -> {
                      request.setMethod("PUT");
                      return request;
                    }))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Mã sản phẩm không được để trống"));
  }
}
