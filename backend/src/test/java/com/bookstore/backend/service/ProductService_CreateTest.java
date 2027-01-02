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
import com.bookstore.backend.support.TestImageFixtures;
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

  private MultipartFile mockImageFile(String filename, String contentType, byte[] bytes)
      throws IOException {
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(bytes.length == 0);
    when(file.getSize()).thenReturn((long) bytes.length);
    when(file.getOriginalFilename()).thenReturn(filename);
    when(file.getContentType()).thenReturn(contentType);
    when(file.getInputStream()).thenAnswer(inv -> new ByteArrayInputStream(bytes));
    return file;
  }

  private MultipartFile validImageFile() throws IOException {
    return mockImageFile("product.webp", "image/webp", TestImageFixtures.validWebpBytes());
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

  @Test
  void testCreateProduct_ValidJpegAndPngAndLosslessWebp_Success() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.save(any(Product.class)))
        .thenAnswer(
            inv -> {
              Product saved = inv.getArgument(0);
              saved.setId("prod-multi");
              return saved;
            });
    when(productImageRepository.save(any(ProductImage.class)))
        .thenAnswer(inv -> inv.getArgument(0));

    List<MultipartFile> files =
        List.of(
            mockImageFile("a.jpg", "image/jpeg", TestImageFixtures.validJpegBytes()),
            mockImageFile("b.png", "image/png", TestImageFixtures.validPngBytes()),
            mockImageFile("c.webp", "image/webp", TestImageFixtures.validLosslessWebpBytes()));

    ProductDetailDTO result = productService.createProduct(validProduct, files);
    assertEquals(3, result.getImages().size());
  }

  @Test
  void testCreateProduct_HeaderOnly16ByteWebpAndPng_Rejected() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile headerOnlyWebp =
        mockImageFile("fake16.webp", "image/webp", TestImageFixtures.HEADER_ONLY_WEBP_16_BYTES);
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(headerOnlyWebp)));

    MultipartFile headerOnlyPng =
        mockImageFile("fake16.png", "image/png", TestImageFixtures.HEADER_ONLY_PNG_16_BYTES);
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(headerOnlyPng)));
  }

  @Test
  void testCreateProduct_TruncatedImages_Rejected() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile truncPng =
        mockImageFile("trunc.png", "image/png", TestImageFixtures.truncatedPngBytes());
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(truncPng)));

    MultipartFile truncJpeg =
        mockImageFile("trunc.jpg", "image/jpeg", TestImageFixtures.truncatedJpegBytes());
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(truncJpeg)));

    MultipartFile truncWebp =
        mockImageFile("trunc.webp", "image/webp", TestImageFixtures.truncatedWebpBytes());
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(truncWebp)));
  }

  @Test
  void testCreateProduct_EmptyFile_Rejected() {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile empty = mock(MultipartFile.class);
    when(empty.isEmpty()).thenReturn(true);

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(empty)));
  }

  @Test
  void testCreateProduct_MimeAndContentMismatch_Rejected() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    // Đuôi .png + MIME image/png nhưng nội dung thực là JPEG
    MultipartFile mismatch =
        mockImageFile("mismatch.png", "image/png", TestImageFixtures.validJpegBytes());
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(mismatch)));
  }

  @Test
  void testCreateProduct_OversizedPixelDimensions_Rejected() throws IOException {
    when(productRepository.findByName("Bút gel xanh 0,5 mm")).thenReturn(Optional.empty());
    when(productRepository.findBySlug("but-gel-xanh-0-5-mm")).thenReturn(Optional.empty());
    when(categoryRepository.findById("cat1")).thenReturn(Optional.of(activeCategory));
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    MultipartFile hugeDimPng =
        mockImageFile(
            "bomb.png", "image/png", TestImageFixtures.oversizedDimensionPngBytes(5000, 5000));
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.createProduct(validProduct, List.of(hugeDimPng)));
  }
}
