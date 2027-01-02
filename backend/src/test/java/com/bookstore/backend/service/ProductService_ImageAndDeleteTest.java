package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.nio.file.Files;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductService_ImageAndDeleteTest {

  @TempDir Path tempDir;

  @Mock private ProductRepository productRepository;
  @Mock private ProductImageRepository productImageRepository;
  @Mock private OrderDetailRepository orderDetailRepository;
  @Mock private CartItemRepository cartItemRepository;
  @Mock private CategoryRepository categoryRepository;
  @Mock private BrandRepository brandRepository;

  @InjectMocks private ProductService productService;

  private Product product;

  @BeforeEach
  void setup() {
    productService.setUploadDir(tempDir.toString());
    Category category = Category.builder().id("cat1").status(1).build();
    product =
        Product.builder().id("prod1").name("Bút gel xanh").status(1).category(category).build();
    lenient().when(productRepository.findByIdForUpdate("prod1")).thenReturn(Optional.of(product));
  }

  private MultipartFile mockImageFile(String filename, String contentType, byte[] bytes)
      throws IOException {
    MultipartFile file = mock(MultipartFile.class);
    lenient().when(file.isEmpty()).thenReturn(bytes.length == 0);
    lenient().when(file.getSize()).thenReturn((long) bytes.length);
    lenient().when(file.getOriginalFilename()).thenReturn(filename);
    lenient().when(file.getContentType()).thenReturn(contentType);
    lenient().when(file.getInputStream()).thenAnswer(inv -> new ByteArrayInputStream(bytes));
    return file;
  }

  @Test
  void testDeleteProduct_Success() {
    when(productRepository.findById("prod1")).thenReturn(Optional.of(product));
    when(orderDetailRepository.existsByProduct(product)).thenReturn(false);
    when(cartItemRepository.existsByProduct(product)).thenReturn(false);
    when(productImageRepository.findByProduct(product)).thenReturn(List.of());

    assertDoesNotThrow(() -> productService.deleteProduct("prod1"));
    verify(productRepository).deleteById("prod1");
  }

  @Test
  void testDeleteProduct_NotFound() {
    when(productRepository.findById("prod1")).thenReturn(Optional.empty());
    assertThrows(EntityNotFoundException.class, () -> productService.deleteProduct("prod1"));
  }

  @Test
  void testDeleteProduct_InOrder() {
    when(productRepository.findById("prod1")).thenReturn(Optional.of(product));
    when(orderDetailRepository.existsByProduct(product)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> productService.deleteProduct("prod1"));
  }

  @Test
  void testDeleteProduct_InCart() {
    when(productRepository.findById("prod1")).thenReturn(Optional.of(product));
    when(orderDetailRepository.existsByProduct(product)).thenReturn(false);
    when(cartItemRepository.existsByProduct(product)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> productService.deleteProduct("prod1"));
  }

  @Test
  void testDeleteProduct_DeleteImagesSuccess() {
    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .image("/uploads/products/prod1/old.webp")
            .product(product)
            .build();

    when(productRepository.findById("prod1")).thenReturn(Optional.of(product));
    when(orderDetailRepository.existsByProduct(product)).thenReturn(false);
    when(cartItemRepository.existsByProduct(product)).thenReturn(false);
    when(productImageRepository.findByProduct(product)).thenReturn(List.of(img));

    assertDoesNotThrow(() -> productService.deleteProduct("prod1"));
    verify(productImageRepository).deleteAll(anyList());
    verify(productRepository).deleteById("prod1");
  }

  @Test
  void testUpdateProductImages_EmptyLists_Rejected() {
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(), List.of(), "prod1"));
  }

  @Test
  void testUpdateProductImages_MissingOrBlankProductId_Rejected() throws IOException {
    MultipartFile file =
        mockImageFile("new.webp", "image/webp", TestImageFixtures.validWebpBytes());
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(file), List.of("img1"), null));
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(file), List.of("img1"), "   "));
  }

  @Test
  void testUpdateProductImages_MismatchedListSizes_Rejected() throws IOException {
    MultipartFile file1 = mockImageFile("a.webp", "image/webp", TestImageFixtures.validWebpBytes());
    MultipartFile file2 =
        mockImageFile("b.webp", "image/webp", TestImageFixtures.validWebpBytesAlt());

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(file1, file2), List.of("img1"), "prod1"));
  }

  @Test
  void testUpdateProductImages_DuplicateImageIds_Rejected() throws IOException {
    MultipartFile file1 = mockImageFile("a.webp", "image/webp", TestImageFixtures.validWebpBytes());
    MultipartFile file2 =
        mockImageFile("b.webp", "image/webp", TestImageFixtures.validWebpBytesAlt());

    assertThrows(
        IllegalArgumentException.class,
        () ->
            productService.updateProductImages(
                List.of(file1, file2), List.of("img1", "img1"), "prod1"));
  }

  @Test
  void testUpdateProductImages_InvalidExtension() {
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getOriginalFilename()).thenReturn("invalid.exe");

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(file), List.of("img1"), "prod1"));
  }

  @Test
  void testUpdateProductImages_InvalidMime() {
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getOriginalFilename()).thenReturn("test.jpg");
    when(file.getContentType()).thenReturn("binary/octet-stream");

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(file), List.of("img1"), "prod1"));
  }

  @Test
  void testUpdateProductImages_ImageNotFound() throws IOException {
    MultipartFile file =
        mockImageFile("test.jpg", "image/jpeg", TestImageFixtures.validJpegBytes());
    when(productImageRepository.findById("img1")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> productService.updateProductImages(List.of(file), List.of("img1"), "prod1"));
  }

  @Test
  void testUpdateProductImages_IOException_KeepsOldFileIntact() throws IOException {
    MultipartFile file =
        mockImageFile("test.jpg", "image/jpeg", TestImageFixtures.validJpegBytes());
    Path productDir = tempDir.resolve("products").resolve("prod1");
    Files.createDirectories(productDir);
    Path oldFile = productDir.resolve("test.jpg");
    Files.writeString(oldFile, "old-safe-content");

    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .product(product)
            .image("/uploads/products/prod1/test.jpg")
            .build();

    when(productImageRepository.findById("img1")).thenReturn(Optional.of(img));
    doThrow(new IOException("FAIL")).when(file).transferTo(any(File.class));

    assertThrows(
        RuntimeException.class,
        () -> productService.updateProductImages(List.of(file), List.of("img1"), "prod1"));
    assertTrue(Files.exists(oldFile));
    assertTrue("old-safe-content".equals(Files.readString(oldFile)));
  }

  @Test
  void testUpdateProductImages_Success() throws IOException {
    byte[] validWebp = TestImageFixtures.validWebpBytes();
    MultipartFile file = mockImageFile("test.webp", "image/webp", validWebp);

    Path productDir = tempDir.resolve("products").resolve("prod1");
    Files.createDirectories(productDir);
    Path oldFile = productDir.resolve("test.webp");
    Files.writeString(oldFile, "old-content");

    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .product(product)
            .image("/uploads/products/prod1/test.webp")
            .build();

    when(productImageRepository.findById("img1")).thenReturn(Optional.of(img));

    doAnswer(
            inv -> {
              File dest = inv.getArgument(0);
              Files.write(dest.toPath(), validWebp);
              return null;
            })
        .when(file)
        .transferTo(any(File.class));

    assertDoesNotThrow(
        () -> productService.updateProductImages(List.of(file), List.of("img1"), "prod1"));
    verify(productImageRepository).save(img);
    assertTrue(!Files.exists(oldFile));
  }

  @Test
  void testDeleteProductImage_MissingOrBlankProductId_Rejected() {
    assertThrows(
        IllegalArgumentException.class, () -> productService.deleteProductImage("img1", null));
    assertThrows(
        IllegalArgumentException.class, () -> productService.deleteProductImage("img1", "   "));
  }

  @Test
  void testDeleteProductImage_Success_WhenMultipleImagesExist() {
    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .product(product)
            .image("/uploads/products/prod1/img1.webp")
            .build();

    when(productImageRepository.findById("img1")).thenReturn(Optional.of(img));
    when(productImageRepository.countByProduct(product)).thenReturn(2L);

    assertDoesNotThrow(() -> productService.deleteProductImage("img1", "prod1"));
    verify(productImageRepository).delete(img);
  }

  @Test
  void testDeleteProductImage_RejectLastImageOfActiveProduct() {
    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .product(product)
            .image("/uploads/products/prod1/img1.webp")
            .build();

    when(productImageRepository.findById("img1")).thenReturn(Optional.of(img));
    when(productImageRepository.countByProduct(product)).thenReturn(1L);

    assertThrows(
        IllegalStateException.class, () -> productService.deleteProductImage("img1", "prod1"));
  }

  @Test
  void testDeleteProductImage_NotFound() {
    when(productImageRepository.findById("img404")).thenReturn(Optional.empty());
    assertThrows(
        EntityNotFoundException.class, () -> productService.deleteProductImage("img404", "prod1"));
  }

  @Test
  void testDeleteProductImage_FileNotFound_StillDeletesRecord() {
    Product hiddenProduct = Product.builder().id("prod2").status(0).build();
    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .product(hiddenProduct)
            .image("/uploads/products/prod2/notfound.webp")
            .build();

    when(productRepository.findByIdForUpdate("prod2")).thenReturn(Optional.of(hiddenProduct));
    when(productImageRepository.findById("img1")).thenReturn(Optional.of(img));

    assertDoesNotThrow(() -> productService.deleteProductImage("img1", "prod2"));
    verify(productImageRepository).delete(img);
  }

  @Test
  void testUpdateProductImages_WrongProductOwnership_Rejected() throws IOException {
    MultipartFile file =
        mockImageFile("new.webp", "image/webp", TestImageFixtures.validWebpBytes());

    Product otherProduct = Product.builder().id("prod-other").status(1).build();
    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .product(otherProduct)
            .image("/uploads/products/prod-other/a.webp")
            .build();
    when(productImageRepository.findById("img1")).thenReturn(Optional.of(img));

    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(file), List.of("img1"), "prod1"));
  }

  @Test
  void testDeleteProductImage_WrongProductOwnership_Rejected() {
    Product otherProduct = Product.builder().id("prod-other").status(1).build();
    ProductImage img =
        ProductImage.builder()
            .id("img1")
            .product(otherProduct)
            .image("/uploads/products/prod-other/a.webp")
            .build();
    when(productImageRepository.findById("img1")).thenReturn(Optional.of(img));

    assertThrows(
        IllegalArgumentException.class, () -> productService.deleteProductImage("img1", "prod1"));
  }

  @Test
  void testUpdateProductImages_FakeContentAndHeaderOnly16Bytes_Rejected() throws IOException {
    MultipartFile fakeFile =
        mockImageFile(
            "fake.webp", "image/webp", "plain text not webp".getBytes(StandardCharsets.UTF_8));
    assertThrows(
        IllegalArgumentException.class,
        () -> productService.updateProductImages(List.of(fakeFile), List.of("img1"), "prod1"));

    MultipartFile headerOnlyWebp =
        mockImageFile("fake16.webp", "image/webp", TestImageFixtures.HEADER_ONLY_WEBP_16_BYTES);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            productService.updateProductImages(List.of(headerOnlyWebp), List.of("img1"), "prod1"));
  }
}
