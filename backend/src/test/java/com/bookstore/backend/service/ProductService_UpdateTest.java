package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.bookstore.backend.support.TestImageFixtures;
import jakarta.persistence.EntityNotFoundException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class ProductService_UpdateTest {

  @TempDir Path tempDir;

  @Mock private ProductRepository productRepository;
  @Mock private ProductImageRepository productImageRepository;
  @Mock private OrderDetailRepository orderDetailRepository;
  @Mock private CartItemRepository cartItemRepository;
  @Mock private CategoryRepository categoryRepository;
  @Mock private BrandRepository brandRepository;

  @InjectMocks private ProductService productService;

  private Product existingProduct;
  private Product updatedProduct;
  private Category activeCategory;
  private Brand brand;

  @BeforeEach
  void setup() {
    productService.setUploadDir(tempDir.toString());

    activeCategory =
        Category.builder().id("cat1").status(1).name("Bút viết").slug("but-viet").build();
    brand = Brand.builder().id("br1").name("Nét Mực").slug("net-muc").build();

    existingProduct =
        Product.builder()
            .id("prod1")
            .name("Bút gel cũ")
            .slug("but-gel-cu")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .description("Mô tả cũ")
            .price(10000L)
            .discount(1000L)
            .stock(10)
            .status(1)
            .category(activeCategory)
            .brand(brand)
            .build();

    updatedProduct =
        Product.builder()
            .name("Bút gel mới")
            .saleUnit("cây")
            .specification("1 bút bấm, mực đen")
            .description("Mô tả mới")
            .price(12000L)
            .discount(2000L)
            .stock(20)
            .status(1)
            .category(activeCategory)
            .brand(brand)
            .build();
  }

  @Test
  void testUpdateProduct_Success() throws IOException {
    byte[] validWebp = TestImageFixtures.validWebpBytes();
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getSize()).thenReturn((long) validWebp.length);
    when(file.getOriginalFilename()).thenReturn("abc.webp");
    when(file.getContentType()).thenReturn("image/webp");
    when(file.getInputStream()).thenAnswer(inv -> new ByteArrayInputStream(validWebp));
    doNothing().when(file).transferTo(any(File.class));

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any())).thenReturn(existingProduct);
    when(productImageRepository.findByProduct(existingProduct)).thenReturn(List.of());
    when(productImageRepository.save(any(ProductImage.class)))
        .thenAnswer(inv -> inv.getArgument(0));

    ProductDetailDTO result = productService.updateProduct("prod1", updatedProduct, List.of(file));

    assertEquals("Bút gel mới", result.getName());
    assertEquals("1 bút bấm, mực đen", result.getSpecification());
    verify(productRepository).save(any(Product.class));
    verify(productImageRepository).save(any(ProductImage.class));
  }

  @Test
  void testUpdateProduct_CategoryNotFound() {
    updatedProduct.setCategory(Category.builder().id("catX").build());

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("catX")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_FileTransferException() throws IOException {
    byte[] validJpeg = TestImageFixtures.validJpegBytes();
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getSize()).thenReturn((long) validJpeg.length);
    when(file.getOriginalFilename()).thenReturn("abc.jpg");
    when(file.getContentType()).thenReturn("image/jpeg");
    when(file.getInputStream()).thenAnswer(inv -> new ByteArrayInputStream(validJpeg));
    doThrow(new IOException("FAIL")).when(file).transferTo(any(File.class));

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any())).thenReturn(existingProduct);
    when(productImageRepository.findByProduct(existingProduct)).thenReturn(List.of());

    assertThrows(
        RuntimeException.class,
        () -> productService.updateProduct("prod1", updatedProduct, List.of(file)));
  }

  @Test
  void testUpdateProduct_InvalidPrice() {
    updatedProduct.setPrice(0L);
    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_InvalidDiscountNegative() {
    updatedProduct.setDiscount(-1L);
    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_InvalidDiscountTooLarge() {
    updatedProduct.setDiscount(999999L);
    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_InvalidStock() {
    updatedProduct.setStock(-5);
    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_InvalidSaleUnit() {
    updatedProduct.setSaleUnit("tá");
    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_InvalidFileExtension() {
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getOriginalFilename()).thenReturn("xxx.exe");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProduct("prod1", updatedProduct, List.of(file)));
  }

  @Test
  void testUpdateProduct_InvalidMimeType() {
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getOriginalFilename()).thenReturn("img.png");
    when(file.getContentType()).thenReturn("application/octet-stream");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProduct("prod1", updatedProduct, List.of(file)));
  }

  @Test
  void testUpdateProduct_ChangeSaleUnit_WhenInOrder_Rejected() {
    updatedProduct.setSaleUnit("hộp");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(orderDetailRepository.existsByProduct(existingProduct)).thenReturn(true);

    assertThrows(
        IllegalStateException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_ChangeSaleUnit_WhenInCart_Rejected() {
    updatedProduct.setSaleUnit("hộp");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(orderDetailRepository.existsByProduct(existingProduct)).thenReturn(false);
    when(cartItemRepository.existsByProduct(existingProduct)).thenReturn(true);

    assertThrows(
        IllegalStateException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_ChangeSaleUnit_WhenStockPositive_Rejected() {
    existingProduct.setStock(10);
    updatedProduct.setSaleUnit("hộp");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(orderDetailRepository.existsByProduct(existingProduct)).thenReturn(false);
    when(cartItemRepository.existsByProduct(existingProduct)).thenReturn(false);

    assertThrows(
        IllegalStateException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_ChangeSaleUnit_WhenNoTransactionsAndZeroStock_Allowed() {
    existingProduct.setStock(0);
    updatedProduct.setSaleUnit("hộp");
    updatedProduct.setSpecification("12 bút bấm, mực đen");
    updatedProduct.setStock(5);

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(orderDetailRepository.existsByProduct(existingProduct)).thenReturn(false);
    when(cartItemRepository.existsByProduct(existingProduct)).thenReturn(false);
    when(productRepository.save(any())).thenReturn(existingProduct);
    when(productImageRepository.findByProduct(existingProduct)).thenReturn(List.of());

    ProductDetailDTO result = productService.updateProduct("prod1", updatedProduct, null);

    assertEquals("hộp", result.getSaleUnit());
    assertEquals("12 bút bấm, mực đen", result.getSpecification());
    // T06.3: updateProduct bảo toàn tồn kho hiện tại trong DB (0), không ghi đè từ form sửa sản
    // phẩm
    assertEquals(0, result.getStock());
  }

  @Test
  void testUpdateProduct_PreservesLatestDatabaseStock_DoesNotOverwrite() {
    existingProduct.setStock(78);
    updatedProduct.setStock(80);

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any())).thenReturn(existingProduct);
    when(productImageRepository.findByProduct(existingProduct)).thenReturn(List.of());

    ProductDetailDTO result = productService.updateProduct("prod1", updatedProduct, null);

    assertEquals(78, result.getStock());
  }

  @Test
  void testUpdateProduct_EditSpecificationWordingOnly_WhenInOrder_Allowed() {
    existingProduct.setSaleUnit("ram");
    existingProduct.setSpecification("A4, 80 g/m², 500 tờ/ram");
    updatedProduct.setSaleUnit("ram");
    updatedProduct.setSpecification("Khổ A4, định lượng 80 g/m², 500 tờ/ram");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any())).thenReturn(existingProduct);
    when(productImageRepository.findByProduct(existingProduct)).thenReturn(List.of());

    ProductDetailDTO result = productService.updateProduct("prod1", updatedProduct, null);

    assertEquals("Khổ A4, định lượng 80 g/m², 500 tờ/ram", result.getSpecification());
  }

  @Test
  void testUpdateProduct_ChangePackagingSpecification_WhenInOrder_Rejected() {
    existingProduct.setSaleUnit("ram");
    existingProduct.setSpecification("A4, 80 g/m², 500 tờ/ram");
    updatedProduct.setSaleUnit("ram");
    updatedProduct.setSpecification("A4, 80 g/m², 250 tờ/ram");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(orderDetailRepository.existsByProduct(existingProduct)).thenReturn(true);

    assertThrows(
        IllegalStateException.class,
        () -> productService.updateProduct("prod1", updatedProduct, null));
  }

  @Test
  void testUpdateProduct_ChangePackagingSpecification_WhenNoTransactions_Allowed() {
    existingProduct.setSaleUnit("ram");
    existingProduct.setSpecification("A4, 80 g/m², 500 tờ/ram");
    updatedProduct.setSaleUnit("ram");
    updatedProduct.setSpecification("A4, 80 g/m², 250 tờ/ram");

    when(productRepository.findById("prod1")).thenReturn(Optional.of(existingProduct));
    when(productRepository.findByName("Bút gel mới")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-moi")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(orderDetailRepository.existsByProduct(existingProduct)).thenReturn(false);
    when(cartItemRepository.existsByProduct(existingProduct)).thenReturn(false);
    when(productRepository.save(any())).thenReturn(existingProduct);
    when(productImageRepository.findByProduct(existingProduct)).thenReturn(List.of());

    ProductDetailDTO result = productService.updateProduct("prod1", updatedProduct, null);

    assertEquals("A4, 80 g/m², 250 tờ/ram", result.getSpecification());
  }
}
