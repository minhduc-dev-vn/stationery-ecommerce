package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.OrderDetailRepository;
import com.bookstore.backend.repository.ProductImageRepository;
import com.bookstore.backend.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class ProductService_UpdateStatusTest {

  @Mock private ProductRepository productRepository;
  @Mock private ProductImageRepository productImageRepository;
  @Mock private OrderDetailRepository orderDetailRepository;
  @Mock private CartItemRepository cartItemRepository;
  @Mock private CategoryRepository categoryRepository;
  @Mock private BrandRepository brandRepository;

  @InjectMocks private ProductService productService;

  private Product productActiveCategory;
  private Product productHiddenCategory;

  @BeforeEach
  void setup() {
    Category activeCategory = Category.builder().id("cat1").status(1).name("Bút viết").build();
    Category hiddenCategory = Category.builder().id("cat2").status(0).name("Danh mục ẩn").build();

    productActiveCategory =
        Product.builder().id("prod1").status(0).category(activeCategory).build();
    productHiddenCategory =
        Product.builder().id("prod2").status(0).category(hiddenCategory).build();
  }

  @Test
  void testUpdateProductStatus_Success() {
    when(productRepository.findById("prod1")).thenReturn(Optional.of(productActiveCategory));
    when(productImageRepository.countByProduct(productActiveCategory)).thenReturn(1L);
    when(productRepository.save(any(Product.class))).thenReturn(productActiveCategory);

    Product updated = productService.updateProductStatus("prod1", 1);

    assertEquals(1, updated.getStatus());
    verify(productRepository).save(any(Product.class));
  }

  @Test
  void testUpdateProductStatus_CategoryHidden() {
    when(productRepository.findById("prod2")).thenReturn(Optional.of(productHiddenCategory));

    assertThrows(IllegalStateException.class, () -> productService.updateProductStatus("prod2", 1));
  }

  @Test
  void testUpdateProductStatus_RejectShowWithoutImages() {
    when(productRepository.findById("prod1")).thenReturn(Optional.of(productActiveCategory));
    when(productImageRepository.countByProduct(productActiveCategory)).thenReturn(0L);

    assertThrows(IllegalStateException.class, () -> productService.updateProductStatus("prod1", 1));
  }

  @Test
  void testUpdateProductStatus_NotFound() {
    when(productRepository.findById("prod404")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> productService.updateProductStatus("prod404", 1));
  }

  @Test
  void testUpdateProductStock_Success() {
    when(productRepository.findByIdForUpdate("prod1"))
        .thenReturn(Optional.of(productActiveCategory));
    when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

    Product updated = productService.updateProductStock("prod1", 45);

    assertEquals(45, updated.getStock());
    verify(productRepository).save(productActiveCategory);
  }

  @Test
  void testUpdateProductStock_ZeroAllowed() {
    when(productRepository.findByIdForUpdate("prod1"))
        .thenReturn(Optional.of(productActiveCategory));
    when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

    Product updated = productService.updateProductStock("prod1", 0);

    assertEquals(0, updated.getStock());
  }

  @Test
  void testUpdateProductStock_NegativeRejected() {
    assertThrows(
        IllegalArgumentException.class, () -> productService.updateProductStock("prod1", -1));
  }

  @Test
  void testUpdateProductStock_ExceedsMaxRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductStock("prod1", ProductService.MAX_STOCK + 1));
  }

  @Test
  void testUpdateProductStock_NotFound() {
    when(productRepository.findByIdForUpdate("prod404")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> productService.updateProductStock("prod404", 10));
  }
}
