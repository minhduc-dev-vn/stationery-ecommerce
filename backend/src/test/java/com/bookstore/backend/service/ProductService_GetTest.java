package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.ProductDTO;
import com.bookstore.backend.dto.ProductDetailDTO;
import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.OrderDetailRepository;
import com.bookstore.backend.repository.ProductImageRepository;
import com.bookstore.backend.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class ProductService_GetTest {

  @Mock private ProductRepository productRepository;
  @Mock private ProductImageRepository productImageRepository;
  @Mock private OrderDetailRepository orderDetailRepository;
  @Mock private CartItemRepository cartItemRepository;
  @Mock private CategoryRepository categoryRepository;
  @Mock private BrandRepository brandRepository;

  @InjectMocks private ProductService productService;

  private Product sampleProduct;

  @BeforeEach
  void setup() {
    ProductImage img1 =
        ProductImage.builder()
            .id("img1")
            .image("/uploads/products/p1/img1.webp")
            .createdAt(LocalDateTime.now().minusDays(1))
            .build();

    ProductImage img2 =
        ProductImage.builder()
            .id("img2")
            .image("/uploads/products/p1/img2.webp")
            .createdAt(LocalDateTime.now())
            .build();

    Category category =
        Category.builder().id("cat1").name("Bút viết").slug("but-viet").status(1).build();

    Brand brand = Brand.builder().id("br1").name("Nét Mực").slug("net-muc").build();

    sampleProduct =
        Product.builder()
            .id("prod1")
            .name("Bút gel xanh 0,5 mm")
            .slug("but-gel-xanh-0-5-mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .description("Bút gel viết êm")
            .price(10000L)
            .discount(1000L)
            .status(1)
            .stock(80)
            .createdAt(LocalDateTime.now())
            .brand(brand)
            .category(category)
            .images(List.of(img1, img2))
            .build();
  }

  @Test
  void testGetAllProducts_Success() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findAll(any(Pageable.class))).thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(50L);

    Page<ProductDTO> result = productService.getAllProducts(1, 10, null, null);

    assertEquals(1, result.getTotalElements());
    assertEquals("Bút gel xanh 0,5 mm", result.getContent().get(0).getName());
    assertEquals("cây", result.getContent().get(0).getSaleUnit());
  }

  @Test
  void testGetAllProducts_WithSearch() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.searchAdmin(eq("mực xanh"), any(), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(20L);

    Page<ProductDTO> result = productService.getAllProducts(1, 10, "mực xanh", null);

    assertEquals(1, result.getTotalElements());
    assertEquals(20L, result.getContent().get(0).getTotalSold());
  }

  @Test
  void testGetAllActiveProducts_Success() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findCatalog(
            isNull(), eq(false), isNull(), eq(1), eq(0L), eq(50000L), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(30L);

    Page<ProductDTO> result = productService.getAllActiveProducts(1, null, null, 0L, 50000L);

    assertEquals(1, result.getTotalElements());
    assertEquals("Bút gel xanh 0,5 mm", result.getContent().get(0).getName());
  }

  @Test
  void testGetDiscountedActiveProducts_Success() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findCatalog(
            isNull(), eq(true), isNull(), eq(1), eq(0L), eq(50000L), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(15L);

    Page<ProductDTO> result = productService.getDiscountedActiveProducts(1, null, null, 0L, 50000L);

    assertEquals(1, result.getTotalElements());
    assertEquals(15L, result.getContent().get(0).getTotalSold());
  }

  @Test
  void testGetActiveProductsByCategory_Success() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findCatalog(
            eq("but-viet"), eq(false), isNull(), anyInt(), eq(0L), eq(50000L), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(10L);

    Page<ProductDTO> result =
        productService.getActiveProductsByCategory("but-viet", 1, null, null, 0L, 50000L);

    assertEquals(1, result.getTotalElements());
    assertEquals("Bút gel xanh 0,5 mm", result.getContent().get(0).getName());
  }

  @Test
  void testGetAllProductsByTotalSold_Success() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findByStatusInOrderByTotalSold(anyList(), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(100L);

    List<ProductDTO> result = productService.getAllProductsByTotalSold();

    assertEquals(1, result.size());
  }

  @Test
  void testGetActiveProductsByTotalSold_Success() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findByStatusInOrderByTotalSold(anyList(), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(22L);

    List<ProductDTO> result = productService.getActiveProductsByTotalSold();

    assertEquals(1, result.size());
  }

  @Test
  void testGetProductBySlug_Success() {
    when(productRepository.findBySlugAndStatus("but-gel-xanh-0-5-mm", 1))
        .thenReturn(Optional.of(sampleProduct));

    ProductDetailDTO result = productService.getProductBySlug("but-gel-xanh-0-5-mm");

    assertEquals("Bút gel xanh 0,5 mm", result.getName());
    assertEquals("cây", result.getSaleUnit());
    assertEquals("1 bút bấm, mực xanh", result.getSpecification());
    assertEquals(2, result.getImages().size());
  }

  @Test
  void testGetProductBySlug_NotFound() {
    when(productRepository.findBySlugAndStatus("x", 1)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> productService.getProductBySlug("x"));
  }

  @Test
  void testGetProductById_Success() {
    when(productRepository.findById("prod1")).thenReturn(Optional.of(sampleProduct));

    ProductDetailDTO result = productService.getProductById("prod1");

    assertEquals("Bút gel xanh 0,5 mm", result.getName());
  }

  @Test
  void testGetProductById_NotFound() {
    when(productRepository.findById("x")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> productService.getProductById("x"));
  }

  @Test
  void testGetAllProducts_WithCategoryAndBrandFilters() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findAdminProducts(
            eq("bút"), eq(1), eq("cat1"), eq("br1"), isNull(), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(12L);

    Page<ProductDTO> result = productService.getAllProducts(1, 12, "bút", 1, "cat1", "br1");

    assertEquals(1, result.getTotalElements());
    assertEquals("prod1", result.getContent().get(0).getId());
  }

  @Test
  void testGetAllProducts_WithStockStatusFilter() {
    Page<Product> page = new PageImpl<>(List.of(sampleProduct));
    when(productRepository.findAdminProducts(
            isNull(), isNull(), isNull(), isNull(), eq("out_of_stock"), any(Pageable.class)))
        .thenReturn(page);
    when(orderDetailRepository.findTotalSoldByProduct("prod1")).thenReturn(0L);

    Page<ProductDTO> result =
        productService.getAllProducts(1, 12, null, null, null, null, "out_of_stock");

    assertEquals(1, result.getTotalElements());
  }

  @Test
  void testGetAllProducts_InvalidStockStatusFilter_Throws() {
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.getAllProducts(1, 12, null, null, null, null, "invalid"));
  }

  @Test
  void testGetAllProducts_InvalidStatusFilter_Throws() {
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.getAllProducts(1, 12, null, 2, "cat1", null));
  }
}
