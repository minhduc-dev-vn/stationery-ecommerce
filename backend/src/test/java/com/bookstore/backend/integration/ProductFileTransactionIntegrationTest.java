package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bookstore.backend.dto.ProductDetailDTO;
import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.OrderDetailRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.ProductImageRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.service.ProductService;
import com.bookstore.backend.support.TestImageFixtures;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * Kiểm thử tích hợp vòng đời file và transaction THẬT (không gắn @Transactional trên class) nhằm
 * xác minh chính xác thời điểm commit (afterCommit xóa file cũ/thư mục cũ), rollback (dọn sạch file
 * mới/file ghi dở) và xóa đồng thời 2 ảnh cuối của sản phẩm đang bán.
 */
@SpringBootTest
@ActiveProfiles("test")
class ProductFileTransactionIntegrationTest {

  @Value("${app.upload-dir}")
  private String uploadDir;

  @Autowired private ProductService productService;
  @Autowired private TransactionTemplate transactionTemplate;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private ProductImageRepository productImageRepository;
  @Autowired private OrderDetailRepository orderDetailRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private CartItemRepository cartItemRepository;
  @Autowired private UserRepository userRepository;

  private Category category;
  private Brand brand;

  @BeforeEach
  void beforeEach() throws IOException {
    cleanupDatabaseAndFiles();

    category =
        categoryRepository.save(
            Category.builder()
                .name("Bút viết")
                .slug("but-viet")
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());
    brand =
        brandRepository.save(
            Brand.builder().name("Nét Mực").slug("net-muc").createdAt(LocalDateTime.now()).build());
  }

  @AfterEach
  void afterEach() throws IOException {
    cleanupDatabaseAndFiles();
  }

  private void cleanupDatabaseAndFiles() throws IOException {
    orderDetailRepository.deleteAll();
    orderRepository.deleteAll();
    cartItemRepository.deleteAll();
    productImageRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    brandRepository.deleteAll();
    userRepository.deleteAll();

    Path productsUploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("products");
    if (Files.exists(productsUploadRoot)) {
      try (Stream<Path> walk = Files.walk(productsUploadRoot)) {
        walk.sorted(Comparator.reverseOrder())
            .forEach(
                p -> {
                  try {
                    Files.deleteIfExists(p);
                  } catch (IOException ignored) {
                  }
                });
      }
    }
  }

  private Product newProduct(String name) {
    Product p = new Product();
    p.setName(name);
    p.setSaleUnit("cây");
    p.setSpecification("1 bút bấm, mực xanh");
    p.setDescription("Sản phẩm kiểm thử vòng đời file");
    p.setPrice(10000L);
    p.setDiscount(1000L);
    p.setStock(50);
    p.setStatus(1);
    p.setCategory(Category.builder().id(category.getId()).build());
    p.setBrand(Brand.builder().id(brand.getId()).build());
    return p;
  }

  private Path resolveDiskPath(String relativeImageUrl) {
    String rel = relativeImageUrl.substring("/uploads/".length());
    return Paths.get(uploadDir).toAbsolutePath().normalize().resolve(rel);
  }

  private List<Path> listFilesInDir(Path dir) throws IOException {
    if (!Files.exists(dir)) {
      return List.of();
    }
    try (Stream<Path> s = Files.list(dir)) {
      return s.filter(Files::isRegularFile).collect(Collectors.toList());
    }
  }

  /** File hợp lệ về nội dung nhưng cố tình ghi dở dữ liệu rồi ném IOException khi transferTo. */
  private static class PartialWriteFailingMultipartFile implements MultipartFile {
    private final String filename;
    private final String contentType;
    private final byte[] validBytes;

    PartialWriteFailingMultipartFile(String filename, String contentType, byte[] validBytes) {
      this.filename = filename;
      this.contentType = contentType;
      this.validBytes = validBytes;
    }

    @Override
    public String getName() {
      return "files";
    }

    @Override
    public String getOriginalFilename() {
      return filename;
    }

    @Override
    public String getContentType() {
      return contentType;
    }

    @Override
    public boolean isEmpty() {
      return false;
    }

    @Override
    public long getSize() {
      return validBytes.length;
    }

    @Override
    public byte[] getBytes() {
      return validBytes;
    }

    @Override
    public InputStream getInputStream() {
      return new ByteArrayInputStream(validBytes);
    }

    @Override
    public void transferTo(File dest) throws IOException {
      // Giả lập file bị ghi dở 1 phần xuống đĩa trước khi gặp lỗi IO
      Files.write(dest.toPath(), new byte[] {1, 2, 3, 4});
      throw new IOException("Simulated mid-write disk error");
    }
  }

  // 1. Thêm sản phẩm thành công -> file ảnh tồn tại thật trên đĩa và giải mã được
  @Test
  void createProduct_committed_persistsDecodableImageOnDisk() throws IOException {
    MockMultipartFile webpFile =
        new MockMultipartFile(
            "files", "pen.webp", "image/webp", TestImageFixtures.validWebpBytes());

    ProductDetailDTO created =
        productService.createProduct(newProduct("Bút thử 1"), List.of(webpFile));

    assertThat(created.getImages()).hasSize(1);
    Path savedFile = resolveDiskPath(created.getImages().get(0).getImage());
    assertThat(Files.exists(savedFile)).isTrue();
    BufferedImage decoded = ImageIO.read(savedFile.toFile());
    assertThat(decoded).isNotNull();
    assertThat(decoded.getWidth()).isEqualTo(4);
    assertThat(decoded.getHeight()).isEqualTo(4);
  }

  // 2. Lưu DB thất bại / rollback sau khi đã tạo file mới -> DB rollback và file mới được dọn sạch
  @Test
  void createProduct_whenTransactionRollsBackAfterFileSave_cleansUpNewFilesAndRollsBackDb()
      throws IOException {
    MockMultipartFile pngFile =
        new MockMultipartFile("files", "pen.png", "image/png", TestImageFixtures.validPngBytes());

    final List<Path> createdDuringTx = new ArrayList<>();
    transactionTemplate.executeWithoutResult(
        status -> {
          ProductDetailDTO created =
              productService.createProduct(newProduct("Bút rollback"), List.of(pngFile));
          Path diskPath = resolveDiskPath(created.getImages().get(0).getImage());
          assertThat(Files.exists(diskPath)).isTrue();
          createdDuringTx.add(diskPath);
          // Giả lập lỗi DB / rollback transaction sau khi file đã được lưu trên đĩa
          status.setRollbackOnly();
        });

    assertThat(productRepository.findAll()).isEmpty();
    assertThat(productImageRepository.findAll()).isEmpty();
    assertThat(createdDuringTx).hasSize(1);
    assertThat(Files.exists(createdDuringTx.get(0))).isFalse();
  }

  // 3. Thay ảnh thành công -> file mới tồn tại, DB trỏ file mới, file cũ bị xóa SAU COMMIT
  @Test
  void replaceImage_committed_createsNewFileUpdatesDbAndDeletesOldFileAfterCommit()
      throws IOException {
    MockMultipartFile initialFile =
        new MockMultipartFile(
            "files", "old.webp", "image/webp", TestImageFixtures.validWebpBytes());
    ProductDetailDTO created =
        productService.createProduct(newProduct("Bút thay ảnh"), List.of(initialFile));

    String imageId = created.getImages().get(0).getId();
    Path oldPath = resolveDiskPath(created.getImages().get(0).getImage());
    assertThat(Files.exists(oldPath)).isTrue();

    byte[] newPngBytes = TestImageFixtures.validPngBytesAlt();
    MockMultipartFile replacement =
        new MockMultipartFile("files", "new.png", "image/png", newPngBytes);

    productService.updateProductImages(List.of(replacement), List.of(imageId), created.getId());

    ProductImage updatedImg = productImageRepository.findById(imageId).orElseThrow();
    Path newPath = resolveDiskPath(updatedImg.getImage());

    assertThat(newPath).isNotEqualTo(oldPath);
    assertThat(Files.exists(newPath)).isTrue();
    assertThat(Files.readAllBytes(newPath)).isEqualTo(newPngBytes);
    // File cũ phải bị xóa sau khi transaction commit thành công
    assertThat(Files.exists(oldPath)).isFalse();
  }

  // 4. Thay ảnh thất bại (rollback sau khi tạo file mới) -> DB giữ đường dẫn cũ, file cũ nguyên
  // vẹn, 0 file mồ côi
  @Test
  void replaceImage_whenRollbackOccurs_keepsOldFileAndDbAndCleansUpNewFile() throws IOException {
    byte[] initialBytes = TestImageFixtures.validWebpBytes();
    MockMultipartFile initialFile =
        new MockMultipartFile("files", "old.webp", "image/webp", initialBytes);
    ProductDetailDTO created =
        productService.createProduct(newProduct("Bút thay lỗi"), List.of(initialFile));

    String imageId = created.getImages().get(0).getId();
    String oldUrl = created.getImages().get(0).getImage();
    Path oldPath = resolveDiskPath(oldUrl);
    Path productDir = oldPath.getParent();

    MockMultipartFile replacement =
        new MockMultipartFile(
            "files", "new.png", "image/png", TestImageFixtures.validPngBytesAlt());

    transactionTemplate.executeWithoutResult(
        status -> {
          productService.updateProductImages(
              List.of(replacement), List.of(imageId), created.getId());
          status.setRollbackOnly();
        });

    ProductImage afterRollback = productImageRepository.findById(imageId).orElseThrow();
    assertThat(afterRollback.getImage()).isEqualTo(oldUrl);
    assertThat(Files.exists(oldPath)).isTrue();
    assertThat(Files.readAllBytes(oldPath)).isEqualTo(initialBytes);
    // Chỉ còn đúng 1 file gốc trong thư mục sản phẩm, không có file mới bị bỏ lại
    assertThat(listFilesInDir(productDir)).containsExactly(oldPath);
  }

  // 5. Thay nhiều ảnh bị lỗi ở ảnh thứ 2 (file thứ 2 ghi dở rồi ném IOException) -> không mất ảnh
  // cũ, không cập nhật dở, không để lại file mồ côi/ghi dở
  @Test
  void replaceMultipleImages_whenSecondFileFailsMidTransfer_rollsBackEverythingWithNoOrphans()
      throws IOException {
    byte[] bytes1 = TestImageFixtures.validWebpBytes();
    byte[] bytes2 = TestImageFixtures.validPngBytes();
    ProductDetailDTO created =
        productService.createProduct(
            newProduct("Bút thay 2 ảnh"),
            List.of(
                new MockMultipartFile("files", "img1.webp", "image/webp", bytes1),
                new MockMultipartFile("files", "img2.png", "image/png", bytes2)));

    String imgId1 = created.getImages().get(0).getId();
    String imgId2 = created.getImages().get(1).getId();
    String oldUrl1 = created.getImages().get(0).getImage();
    String oldUrl2 = created.getImages().get(1).getImage();
    Path oldPath1 = resolveDiskPath(oldUrl1);
    Path oldPath2 = resolveDiskPath(oldUrl2);
    byte[] originalOnDisk1 = Files.readAllBytes(oldPath1);
    byte[] originalOnDisk2 = Files.readAllBytes(oldPath2);
    Path productDir = oldPath1.getParent();

    MultipartFile okFirst =
        new MockMultipartFile("files", "ok1.jpg", "image/jpeg", TestImageFixtures.validJpegBytes());
    MultipartFile failingSecond =
        new PartialWriteFailingMultipartFile(
            "fail2.png", "image/png", TestImageFixtures.validPngBytesAlt());

    assertThatThrownBy(
            () ->
                productService.updateProductImages(
                    List.of(okFirst, failingSecond), List.of(imgId1, imgId2), created.getId()))
        .isInstanceOf(RuntimeException.class);

    // DB vẫn giữ nguyên 2 đường dẫn ảnh cũ
    assertThat(productImageRepository.findById(imgId1).orElseThrow().getImage()).isEqualTo(oldUrl1);
    assertThat(productImageRepository.findById(imgId2).orElseThrow().getImage()).isEqualTo(oldUrl2);

    // 2 file gốc nguyên vẹn, và cả file mới thứ 1 lẫn file ghi dở thứ 2 đều được dọn sạch
    assertThat(Files.readAllBytes(oldPath1)).isEqualTo(originalOnDisk1);
    assertThat(Files.readAllBytes(oldPath2)).isEqualTo(originalOnDisk2);
    assertThat(listFilesInDir(productDir)).containsExactlyInAnyOrder(oldPath1, oldPath2);
  }

  // 6. Xóa ảnh thành công -> xóa bản ghi DB và xóa file vật lý SAU COMMIT
  @Test
  void deleteImage_committed_removesDbRecordAndPhysicalFileAfterCommit() throws IOException {
    ProductDetailDTO created =
        productService.createProduct(
            newProduct("Bút xóa 1 ảnh"),
            List.of(
                new MockMultipartFile(
                    "files", "img1.webp", "image/webp", TestImageFixtures.validWebpBytes()),
                new MockMultipartFile(
                    "files", "img2.png", "image/png", TestImageFixtures.validPngBytes())));

    String imgId1 = created.getImages().get(0).getId();
    String imgId2 = created.getImages().get(1).getId();
    Path path1 = resolveDiskPath(created.getImages().get(0).getImage());
    Path path2 = resolveDiskPath(created.getImages().get(1).getImage());

    productService.deleteProductImage(imgId1, created.getId());

    assertThat(productImageRepository.findById(imgId1)).isEmpty();
    assertThat(Files.exists(path1)).isFalse();
    assertThat(productImageRepository.findById(imgId2)).isPresent();
    assertThat(Files.exists(path2)).isTrue();
  }

  // 7. Xóa sản phẩm đủ điều kiện -> xóa DB và xóa thư mục ảnh sau commit, không ảnh hưởng sản phẩm
  // khác
  @Test
  void deleteProduct_committed_removesProductDirectoryWithoutAffectingOtherProducts()
      throws IOException {
    ProductDetailDTO prodA =
        productService.createProduct(
            newProduct("Sản phẩm A"),
            List.of(
                new MockMultipartFile(
                    "files", "a.webp", "image/webp", TestImageFixtures.validWebpBytes())));
    ProductDetailDTO prodB =
        productService.createProduct(
            newProduct("Sản phẩm B"),
            List.of(
                new MockMultipartFile(
                    "files", "b.png", "image/png", TestImageFixtures.validPngBytes())));

    Path dirA = resolveDiskPath(prodA.getImages().get(0).getImage()).getParent();
    Path fileB = resolveDiskPath(prodB.getImages().get(0).getImage());
    assertThat(Files.exists(dirA)).isTrue();
    assertThat(Files.exists(fileB)).isTrue();

    productService.deleteProduct(prodA.getId());

    assertThat(productRepository.findById(prodA.getId())).isEmpty();
    assertThat(productImageRepository.findByProduct(Product.builder().id(prodA.getId()).build()))
        .isEmpty();
    assertThat(Files.exists(dirA)).isFalse();

    // Sản phẩm B hoàn toàn không bị ảnh hưởng
    assertThat(productRepository.findById(prodB.getId())).isPresent();
    assertThat(Files.exists(fileB)).isTrue();
  }

  // 8. Xóa đồng thời 2 ảnh của sản phẩm đang bán có đúng 2 ảnh -> chỉ 1 thành công, 1 bị chặn
  // (409), còn đúng 1 ảnh
  @Test
  void deleteTwoImagesConcurrently_onActiveProductWithTwoImages_preservesLastImage()
      throws Exception {
    ProductDetailDTO created =
        productService.createProduct(
            newProduct("Bút xóa đồng thời"),
            List.of(
                new MockMultipartFile(
                    "files", "c1.webp", "image/webp", TestImageFixtures.validWebpBytes()),
                new MockMultipartFile(
                    "files", "c2.png", "image/png", TestImageFixtures.validPngBytes())));

    String productId = created.getId();
    String imgId1 = created.getImages().get(0).getId();
    String imgId2 = created.getImages().get(1).getId();

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Callable<String> task1 =
          () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
              productService.deleteProductImage(imgId1, productId);
              return "OK";
            } catch (IllegalStateException ex) {
              return "CONFLICT";
            }
          };
      Callable<String> task2 =
          () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
              productService.deleteProductImage(imgId2, productId);
              return "OK";
            } catch (IllegalStateException ex) {
              return "CONFLICT";
            }
          };

      Future<String> f1 = pool.submit(task1);
      Future<String> f2 = pool.submit(task2);
      assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
      start.countDown();

      List<String> outcomes = List.of(f1.get(10, TimeUnit.SECONDS), f2.get(10, TimeUnit.SECONDS));
      assertThat(outcomes).containsExactlyInAnyOrder("OK", "CONFLICT");
    } finally {
      pool.shutdownNow();
    }

    Product remainingProduct = productRepository.findById(productId).orElseThrow();
    List<ProductImage> remainingImages = productImageRepository.findByProduct(remainingProduct);
    assertThat(remainingImages).hasSize(1);
    assertThat(Files.exists(resolveDiskPath(remainingImages.get(0).getImage()))).isTrue();
  }
}
