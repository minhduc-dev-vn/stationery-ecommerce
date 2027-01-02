package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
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
import jakarta.persistence.EntityNotFoundException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
class ProductService_CreateTest {

  @TempDir Path tempDir;

  @Mock private ProductRepository productRepository;
  @Mock private ProductImageRepository productImageRepository;
  @Mock private OrderDetailRepository orderDetailRepository;
  @Mock private CartItemRepository cartItemRepository;
  @Mock private CategoryRepository categoryRepository;
  @Mock private BrandRepository brandRepository;

  @InjectMocks private ProductService productService;

  private Product validProduct;
  private Category activeCategory;
  private Brand brand;

  @BeforeEach
  void setup() {
    productService.setUploadDir(tempDir.toString());

    activeCategory =
        Category.builder().id("cat1").name("Bút viết").slug("but-viet").status(1).build();
    brand = Brand.builder().id("br1").name("Nét Mực").slug("net-muc").build();

    validProduct =
        Product.builder()
            .id("prod1")
            .name("Bút gel xanh 0,5 mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .description("Bút gel viết mượt")
            .price(10000L)
            .discount(1000L)
            .stock(80)
            .status(1)
            .category(activeCategory)
            .brand(brand)
            .build();
  }

  private static final byte[] VALID_WEBP_BYTES =
      new byte[] {
        'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '
      };

  private MultipartFile validImageFile() throws IOException {
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getSize()).thenReturn((long) VALID_WEBP_BYTES.length);
    when(file.getOriginalFilename()).thenReturn("product.webp");
    when(file.getContentType()).thenReturn("image/webp");
    when(file.getInputStream()).thenAnswer(inv -> new ByteArrayInputStream(VALID_WEBP_BYTES));
    return file;
  }

  @Test
  void testCreateProduct_Success() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any(Product.class)))
        .thenAnswer(
            inv -> {
              Product saved = inv.getArgument(0);
              saved.setId("prod123");
              return saved;
            });
    when(productImageRepository.save(any(ProductImage.class)))
        .thenAnswer(
            inv -> {
              ProductImage img = inv.getArgument(0);
              img.setId("img1");
              return img;
            });

    MultipartFile file = validImageFile();

    ProductDetailDTO result = productService.createProduct(validProduct, List.of(file));

    assertNotNull(result.getId());
    assertEquals("cây", result.getSaleUnit());
    assertEquals(1, result.getImages().size());
    verify(productRepository).save(any(Product.class));
    verify(productImageRepository).save(any(ProductImage.class));
  }

  @Test
  void testCreateProduct_NameDuplicate() {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.of(validProduct));

    MultipartFile file = mock(MultipartFile.class);
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(file)));
  }

  @Test
  void testCreateProduct_EmptyFilesRejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of()));
  }

  @Test
  void testCreateProduct_InvalidPrice() {
    validProduct.setPrice(0L);
    assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(validProduct, null));
  }

  @Test
  void testCreateProduct_InvalidDiscountNegative() {
    validProduct.setDiscount(-1L);
    assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(validProduct, null));
  }

  @Test
  void testCreateProduct_InvalidDiscountOverPrice() {
    validProduct.setDiscount(50000L);
    assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(validProduct, null));
  }

  @Test
  void testCreateProduct_InvalidStock() {
    validProduct.setStock(-10);
    assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(validProduct, null));
  }

  @Test
  void testCreateProduct_InvalidSaleUnit() {
    validProduct.setSaleUnit("cuốn");
    assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(validProduct, null));
  }

  @Test
  void testCreateProduct_BlankSpecification() {
    validProduct.setSpecification("   ");
    assertThrows(
        IllegalArgumentException.class, () -> productService.createProduct(validProduct, null));
  }

  @Test
  void testCreateProduct_CategoryNotFound() {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.empty());

    MultipartFile file = mock(MultipartFile.class);
    assertThrows(
        EntityNotFoundException.class,
        () -> productService.createProduct(validProduct, List.of(file)));
  }

  @Test
  void testCreateProduct_BrandNotFound() {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.empty());

    MultipartFile file = mock(MultipartFile.class);
    assertThrows(
        EntityNotFoundException.class,
        () -> productService.createProduct(validProduct, List.of(file)));
  }

  @Test
  void testCreateProduct_CategoryHidden_ForceProductStatusZero() throws IOException {
    Category hiddenCategory = Category.builder().id("cat1").status(0).build();
    validProduct.setCategory(hiddenCategory);

    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(hiddenCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any(Product.class)))
        .thenAnswer(
            inv -> {
              Product p = inv.getArgument(0);
              p.setId("prod123");
              return p;
            });
    when(productImageRepository.save(any(ProductImage.class)))
        .thenAnswer(inv -> inv.getArgument(0));

    ProductDetailDTO result = productService.createProduct(validProduct, List.of(validImageFile()));

    assertEquals(0, result.getStatus());
  }

  @Test
  void testCreateProduct_InvalidFileExtension() {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getOriginalFilename()).thenReturn("test.exe");

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(file)));
  }

  @Test
  void testCreateProduct_InvalidMimeType() {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getOriginalFilename()).thenReturn("test.png");
    when(file.getContentType()).thenReturn("application/octet-stream");

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(file)));
  }

  @Test
  void testCreateProduct_FileTransferError() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any(Product.class)))
        .thenAnswer(
            inv -> {
              Product p = inv.getArgument(0);
              p.setId("prod999");
              return p;
            });

    MultipartFile file = validImageFile();
    doThrow(new IOException("fail")).when(file).transferTo(any(File.class));

    assertThrows(
        RuntimeException.class, () -> productService.createProduct(validProduct, List.of(file)));
  }

  @Test
  void testCreateProduct_FakeImageMagicBytes_Rejected() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile fakePng = mock(MultipartFile.class);
    byte[] textPayload = "this is not a png image".getBytes(StandardCharsets.UTF_8);
    when(fakePng.isEmpty()).thenReturn(false);
    when(fakePng.getSize()).thenReturn((long) textPayload.length);
    when(fakePng.getOriginalFilename()).thenReturn("fake.png");
    when(fakePng.getContentType()).thenReturn("image/png");
    when(fakePng.getInputStream()).thenAnswer(inv -> new ByteArrayInputStream(textPayload));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(fakePng)));
  }

  @Test
  void testCreateProduct_FileExceeds5MB_Rejected() {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile huge = mock(MultipartFile.class);
    when(huge.isEmpty()).thenReturn(false);
    when(huge.getSize()).thenReturn(6L * 1024 * 1024);

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(huge)));
  }

  @Test
  void testCreateProduct_SymbolOnlyNameProducingEmptySlug_Rejected() {
    validProduct.setName("!!! --- ???");
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(mock(MultipartFile.class))));
  }
}
