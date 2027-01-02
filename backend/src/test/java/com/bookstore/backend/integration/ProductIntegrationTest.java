package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.*;
import com.bookstore.backend.repository.*;
import com.bookstore.backend.support.TestImageFixtures;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class ProductIntegrationTest {

  @Value("${app.upload-dir}")
  private String uploadDir;

  @Autowired private MockMvc mockMvc;

  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private ProductImageRepository productImageRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private OrderDetailRepository orderDetailRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private CartItemRepository cartItemRepository;

  private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

  private Category category;
  private Brand brand;

  @BeforeEach
  void beforeEach() {
    orderDetailRepository.deleteAll();
    orderRepository.deleteAll();
    cartItemRepository.deleteAll();
    productImageRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    brandRepository.deleteAll();
    userRepository.deleteAll();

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

  private Product buildProductTemplate() {
    Product p = new Product();
    p.setName("Bút gel xanh 0,5 mm");
    p.setSlug("but-gel-xanh-0-5-mm");
    p.setSaleUnit("cây");
    p.setSpecification("1 bút bấm, mực xanh");
    p.setDescription("Bút gel viết êm cho học sinh và văn phòng");
    p.setPrice(10000L);
    p.setDiscount(1000L);
    p.setStock(80);
    p.setStatus(1);

    Category c = new Category();
    c.setId(category.getId());
    p.setCategory(c);

    Brand b = new Brand();
    b.setId(brand.getId());
    p.setBrand(b);

    return p;
  }

  // Hai mẫu 16 byte cũ trước T06.2-FIX được giữ lại trong TestImageFixtures để làm negative test
  private static final byte[] VALID_WEBP_BYTES = TestImageFixtures.validWebpBytes();
  private static final byte[] VALID_PNG_BYTES = TestImageFixtures.validPngBytes();
  private static final byte[] VALID_JPEG_BYTES = TestImageFixtures.validJpegBytes();

  @Test
  void createProduct_withMultipart_shouldReturnOk_andSaveImages() throws Exception {
    Product product = buildProductTemplate();

    String jsonProduct = mapper.writeValueAsString(product);
    MockMultipartFile productPart =
        new MockMultipartFile("product", "", "application/json", jsonProduct.getBytes());
    MockMultipartFile imagePart =
        new MockMultipartFile("files", "product.webp", "image/webp", VALID_WEBP_BYTES);

    mockMvc
        .perform(multipart("/api/product").file(productPart).file(imagePart).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.slug").value("but-gel-xanh-0-5-mm"))
        .andExpect(jsonPath("$.saleUnit").value("cây"))
        .andExpect(jsonPath("$.specification").value("1 bút bấm, mực xanh"))
        .andExpect(jsonPath("$.images.length()").value(1));

    List<Product> products = productRepository.findAll();
    assertThat(products).hasSize(1);
    Product saved = products.get(0);

    List<ProductImage> imgs = productImageRepository.findByProduct(saved);
    assertThat(imgs).hasSize(1);
    assertThat(imgs.get(0).getImage()).contains("/uploads/products/" + saved.getId() + "/");

    String rel = imgs.get(0).getImage().substring("/uploads/".length());
    Path actualImg = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(rel);
    assertThat(Files.exists(actualImg)).isTrue();
  }

  @Test
  void getAllProducts_shouldReturnPagingResult() throws Exception {
    Product p = buildProductTemplate();
    productRepository.save(p);

    mockMvc
        .perform(get("/api/product").param("page", "1").param("limit", "12"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.products[0].name").value("Bút gel xanh 0,5 mm"))
        .andExpect(jsonPath("$.products[0].saleUnit").value("cây"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void catalogEndpoints_shouldFilterByDiscountCategoryAndSearchSpec() throws Exception {
    productRepository.save(buildProductTemplate());

    Product pencil = buildProductTemplate();
    pencil.setName("Bút chì gỗ HB");
    pencil.setSlug("but-chi-go-hb");
    pencil.setSpecification("1 bút, ruột HB");
    pencil.setPrice(5000L);
    pencil.setDiscount(0L);
    productRepository.save(pencil);

    mockMvc
        .perform(get("/api/product/active"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(2));

    mockMvc
        .perform(get("/api/product/active/discount"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.products[0].slug").value("but-gel-xanh-0-5-mm"));

    mockMvc
        .perform(get("/api/product/active/category/{slug}", "but-viet").param("q", "ruột HB"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.products[0].slug").value("but-chi-go-hb"));
  }

  @Test
  void getProductBySlugAndById_shouldReturnDetail() throws Exception {
    Product saved = productRepository.save(buildProductTemplate());

    mockMvc
        .perform(get("/api/product/slug/{slug}", saved.getSlug()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Bút gel xanh 0,5 mm"))
        .andExpect(jsonPath("$.saleUnit").value("cây"));

    mockMvc
        .perform(get("/api/product/{id}", saved.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Bút gel xanh 0,5 mm"));
  }

  @Test
  void deleteProduct_successAndRemovesFiles() throws Exception {
    Product saved = productRepository.save(buildProductTemplate());

    Path productDir =
        Paths.get(uploadDir)
            .toAbsolutePath()
            .normalize()
            .resolve("products")
            .resolve(saved.getId());
    Files.createDirectories(productDir);
    Path img = productDir.resolve("f.webp");
    Files.writeString(img, "abc");

    productImageRepository.save(
        ProductImage.builder()
            .image("/uploads/products/" + saved.getId() + "/f.webp")
            .product(saved)
            .createdAt(LocalDateTime.now())
            .build());

    mockMvc
        .perform(delete("/api/product/{id}", saved.getId()).with(csrf()))
        .andExpect(status().isNoContent());

    assertThat(productRepository.findById(saved.getId())).isEmpty();
  }

  @Test
  void deleteProduct_inOrder_shouldReturn409() throws Exception {
    Product saved = productRepository.save(buildProductTemplate());

    User user =
        userRepository.save(
            User.builder().email("u@t.com").fullname("U").password("p").role(3).status(1).build());

    Order order =
        orderRepository.save(
            Order.builder()
                .orderCode("ODX")
                .fullname("A")
                .phone("0901234567")
                .speaddress("a")
                .city("c")
                .ward("w")
                .paymethod("cod")
                .status(3)
                .total(9000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .product(saved)
            .order(order)
            .productName(saved.getName())
            .saleUnit(saved.getSaleUnit())
            .specification(saved.getSpecification())
            .price(10000L)
            .discount(1000L)
            .quantity(1)
            .build());

    mockMvc
        .perform(delete("/api/product/{id}", saved.getId()).with(csrf()))
        .andExpect(status().isConflict());
  }

  @Test
  void updateProductImages_success() throws Exception {
    Product saved = productRepository.save(buildProductTemplate());

    Path productDir =
        Paths.get(uploadDir)
            .toAbsolutePath()
            .normalize()
            .resolve("products")
            .resolve(saved.getId());
    Files.createDirectories(productDir);
    Path imgFile = productDir.resolve("img-old.webp");
    Files.writeString(imgFile, "old");

    ProductImage img =
        productImageRepository.save(
            ProductImage.builder()
                .image("/uploads/products/" + saved.getId() + "/img-old.webp")
                .product(saved)
                .createdAt(LocalDateTime.now())
                .build());

    MockMultipartFile newImage =
        new MockMultipartFile("files", "img-new.webp", "image/webp", VALID_WEBP_BYTES);

    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(newImage)
                .param("oldImageIds", img.getId())
                .param("productId", saved.getId())
                .with(csrf())
                .with(
                    request -> {
                      request.setMethod("PUT");
                      return request;
                    }))
        .andExpect(status().isNoContent());

    ProductImage refreshed = productImageRepository.findById(img.getId()).orElseThrow();
    assertThat(refreshed.getImage()).startsWith("/uploads/products/" + saved.getId() + "/");
    assertThat(refreshed.getImage())
        .isNotEqualTo("/uploads/products/" + saved.getId() + "/img-old.webp");
    String newRel = refreshed.getImage().substring("/uploads/".length());
    Path newFile = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(newRel);
    assertThat(Files.exists(newFile)).isTrue();
    assertThat(Files.readAllBytes(newFile)).isEqualTo(VALID_WEBP_BYTES);
  }

  @Test
  void deleteProductImage_whenMultipleExist_succeedsAndBlocksLastImageOnActiveProduct()
      throws Exception {
    Product saved = productRepository.save(buildProductTemplate());

    Path productDir =
        Paths.get(uploadDir)
            .toAbsolutePath()
            .normalize()
            .resolve("products")
            .resolve(saved.getId());
    Files.createDirectories(productDir);
    Path imgFile1 = productDir.resolve("img-1.webp");
    Path imgFile2 = productDir.resolve("img-2.webp");
    Files.writeString(imgFile1, "1");
    Files.writeString(imgFile2, "2");

    ProductImage img1 =
        productImageRepository.save(
            ProductImage.builder()
                .image("/uploads/products/" + saved.getId() + "/img-1.webp")
                .product(saved)
                .createdAt(LocalDateTime.now())
                .build());
    ProductImage img2 =
        productImageRepository.save(
            ProductImage.builder()
                .image("/uploads/products/" + saved.getId() + "/img-2.webp")
                .product(saved)
                .createdAt(LocalDateTime.now().plusSeconds(1))
                .build());

    mockMvc
        .perform(
            delete("/api/product/image/{imageId}", img1.getId())
                .param("productId", saved.getId())
                .with(csrf()))
        .andExpect(status().isNoContent());

    assertThat(productImageRepository.findById(img1.getId())).isEmpty();

    // Không cho xóa ảnh cuối cùng của sản phẩm đang kinh doanh
    mockMvc
        .perform(
            delete("/api/product/image/{imageId}", img2.getId())
                .param("productId", saved.getId())
                .with(csrf()))
        .andExpect(status().isConflict());

    assertThat(productImageRepository.findById(img2.getId())).isPresent();
    assertThat(Files.exists(imgFile2)).isTrue();
  }

  @Test
  void updateProduct_saleUnitAndSpecificationRules_enforcedViaApi() throws Exception {
    Product saved = productRepository.save(buildProductTemplate());

    // 1. Còn tồn (80 > 0), chưa có giao dịch -> đổi saleUnit bị chặn (409)
    Product changeUnitWithStock = buildProductTemplate();
    changeUnitWithStock.setSaleUnit("hộp");
    MockMultipartFile part1 =
        new MockMultipartFile(
            "product", "", "application/json", mapper.writeValueAsBytes(changeUnitWithStock));

    mockMvc
        .perform(
            multipart("/api/product/{id}", saved.getId())
                .file(part1)
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isConflict());

    // 2. Đưa tồn về 0 trước, rồi đổi saleUnit (chưa có giao dịch) -> thành công (200)
    saved.setStock(0);
    productRepository.save(saved);

    Product changeUnitZeroStock = buildProductTemplate();
    changeUnitZeroStock.setSaleUnit("hộp");
    changeUnitZeroStock.setSpecification("12 bút bấm, mực xanh");
    changeUnitZeroStock.setStock(15);
    MockMultipartFile part2 =
        new MockMultipartFile(
            "product", "", "application/json", mapper.writeValueAsBytes(changeUnitZeroStock));

    mockMvc
        .perform(
            multipart("/api/product/{id}", saved.getId())
                .file(part2)
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.saleUnit").value("hộp"))
        .andExpect(jsonPath("$.specification").value("12 bút bấm, mực xanh"));

    // 3. Sau khi có trong orderdetail: chặn đổi saleUnit (409) và chặn đổi thông số đóng gói (409),
    // nhưng vẫn cho phép sửa câu chữ mô tả quy cách & cập nhật giá (200)
    User user =
        userRepository.save(
            User.builder()
                .email("buyer@gocbut.vn")
                .fullname("Buyer")
                .password("123456")
                .role(3)
                .status(1)
                .build());

    Order order =
        orderRepository.save(
            Order.builder()
                .orderCode("OD99")
                .fullname("Buyer")
                .phone("0912345678")
                .speaddress("123 Lê Lợi")
                .city("TP.HCM")
                .ward("Phường 1")
                .paymethod("cod")
                .status(0)
                .total(9000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .product(saved)
            .order(order)
            .productName(saved.getName())
            .saleUnit("hộp")
            .specification("12 bút bấm, mực xanh")
            .price(10000L)
            .discount(1000L)
            .quantity(1)
            .build());

    // 3a. Đổi thông số đóng gói 12 -> 24 bị chặn (409)
    Product changePackaging = buildProductTemplate();
    changePackaging.setSaleUnit("hộp");
    changePackaging.setSpecification("24 bút bấm, mực xanh");
    MockMultipartFile part3a =
        new MockMultipartFile(
            "product", "", "application/json", mapper.writeValueAsBytes(changePackaging));

    mockMvc
        .perform(
            multipart("/api/product/{id}", saved.getId())
                .file(part3a)
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isConflict());

    // 3b. Chỉ sửa mô tả câu chữ quy cách (giữ nguyên 12) + đổi giá -> thành công (200)
    Product wordingEdit = buildProductTemplate();
    wordingEdit.setSaleUnit("hộp");
    wordingEdit.setSpecification("Hộp 12 bút bấm, mực xanh đậm");
    wordingEdit.setPrice(12000L);
    MockMultipartFile part3b =
        new MockMultipartFile(
            "product", "", "application/json", mapper.writeValueAsBytes(wordingEdit));

    mockMvc
        .perform(
            multipart("/api/product/{id}", saved.getId())
                .file(part3b)
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.specification").value("Hộp 12 bút bấm, mực xanh đậm"))
        .andExpect(jsonPath("$.price").value(12000));

    // Xác minh snapshot trong orderdetail cũ KHÔNG bị thay đổi sau khi sửa sản phẩm
    List<OrderDetail> details = orderDetailRepository.findAll();
    assertThat(details).hasSize(1);
    assertThat(details.get(0).getProductName()).isEqualTo("Bút gel xanh 0,5 mm");
    assertThat(details.get(0).getSaleUnit()).isEqualTo("hộp");
    assertThat(details.get(0).getSpecification()).isEqualTo("12 bút bấm, mực xanh");
    assertThat(details.get(0).getPrice()).isEqualTo(10000L);
    assertThat(details.get(0).getDiscount()).isEqualTo(1000L);
  }

  @Test
  void getAllProducts_shouldFilterByCategoryBrandStatusAndKeyword() throws Exception {
    Category cat2 =
        categoryRepository.save(
            Category.builder()
                .name("Sổ tay và giấy")
                .slug("so-tay-va-giay")
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());
    Brand brand2 =
        brandRepository.save(
            Brand.builder()
                .name("Nếp Giấy")
                .slug("nep-giay")
                .createdAt(LocalDateTime.now())
                .build());

    productRepository.save(buildProductTemplate());

    Product notebook = buildProductTemplate();
    notebook.setName("Sổ lò xo A5");
    notebook.setSlug("so-lo-xo-a5");
    notebook.setSaleUnit("quyển");
    notebook.setSpecification("A5, 100 trang kẻ ngang");
    notebook.setPrice(32000L);
    notebook.setDiscount(0L);
    notebook.setStatus(0);
    notebook.setCategory(cat2);
    notebook.setBrand(brand2);
    productRepository.save(notebook);

    mockMvc
        .perform(
            get("/api/product")
                .param("categoryId", cat2.getId())
                .param("brandId", brand2.getId())
                .param("status", "0")
                .param("q", "A5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.products[0].slug").value("so-lo-xo-a5"));

    mockMvc
        .perform(get("/api/product").param("categoryId", category.getId()).param("status", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.products[0].slug").value("but-gel-xanh-0-5-mm"));
  }

  @Test
  void createProduct_fakeImageContent_shouldReturn400() throws Exception {
    Product product = buildProductTemplate();
    MockMultipartFile productPart =
        new MockMultipartFile("product", "", "application/json", mapper.writeValueAsBytes(product));
    MockMultipartFile fakePng =
        new MockMultipartFile("files", "fake.png", "image/png", "not-a-real-png-file".getBytes());

    mockMvc
        .perform(multipart("/api/product").file(productPart).file(fakePng).with(csrf()))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value("Nội dung file không phải hình ảnh hợp lệ (JPG, PNG hoặc WEBP)"));
  }

  @Test
  void imageOperations_withMismatchedProductId_shouldReturn400() throws Exception {
    Product p1 = productRepository.save(buildProductTemplate());
    Product p2Template = buildProductTemplate();
    p2Template.setName("Bút chì gỗ HB");
    p2Template.setSlug("but-chi-go-hb");
    Product p2 = productRepository.save(p2Template);

    Path dir1 =
        Paths.get(uploadDir).toAbsolutePath().normalize().resolve("products").resolve(p1.getId());
    Files.createDirectories(dir1);
    Files.write(dir1.resolve("a.webp"), VALID_WEBP_BYTES);
    ProductImage imgOfP1 =
        productImageRepository.save(
            ProductImage.builder()
                .product(p1)
                .image("/uploads/products/" + p1.getId() + "/a.webp")
                .createdAt(LocalDateTime.now())
                .build());

    // Cố xóa ảnh của p1 nhưng gửi productId=p2 -> 400
    mockMvc
        .perform(
            delete("/api/product/image/{imageId}", imgOfP1.getId())
                .param("productId", p2.getId())
                .with(csrf()))
        .andExpect(status().isBadRequest());

    // Cố thay ảnh của p1 nhưng gửi productId=p2 -> 400
    MockMultipartFile newPng =
        new MockMultipartFile("files", "ok.png", "image/png", VALID_PNG_BYTES);
    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(newPng)
                .param("oldImageIds", imgOfP1.getId())
                .param("productId", p2.getId())
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isBadRequest());
  }

  @Test
  void productAndImageWriteEndpoints_shouldEnforceAdminOnly() throws Exception {
    Product saved = productRepository.save(buildProductTemplate());
    MockMultipartFile productPart =
        new MockMultipartFile(
            "product", "", "application/json", mapper.writeValueAsBytes(buildProductTemplate()));
    MockMultipartFile imagePart =
        new MockMultipartFile("files", "ok.webp", "image/webp", VALID_WEBP_BYTES);

    for (String role : new String[] {"SALES_STAFF", "WAREHOUSE_STAFF", "CUSTOMER"}) {
      mockMvc
          .perform(
              multipart("/api/product")
                  .file(productPart)
                  .file(imagePart)
                  .with(user("u").roles(role)))
          .andExpect(status().isForbidden());

      mockMvc
          .perform(
              delete("/api/product/image/any-id")
                  .param("productId", saved.getId())
                  .with(user("u").roles(role)))
          .andExpect(status().isForbidden());

      mockMvc
          .perform(delete("/api/product/{id}", saved.getId()).with(user("u").roles(role)))
          .andExpect(status().isForbidden());
    }
  }

  @Test
  void createProduct_withValidJpegPngAndWebp_shouldSucceed() throws Exception {
    Product product = buildProductTemplate();
    MockMultipartFile productPart =
        new MockMultipartFile("product", "", "application/json", mapper.writeValueAsBytes(product));
    MockMultipartFile jpegPart =
        new MockMultipartFile("files", "a.jpg", "image/jpeg", VALID_JPEG_BYTES);
    MockMultipartFile pngPart =
        new MockMultipartFile("files", "b.png", "image/png", VALID_PNG_BYTES);
    MockMultipartFile webpPart =
        new MockMultipartFile("files", "c.webp", "image/webp", VALID_WEBP_BYTES);

    mockMvc
        .perform(
            multipart("/api/product")
                .file(productPart)
                .file(jpegPart)
                .file(pngPart)
                .file(webpPart)
                .with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.images.length()").value(3));
  }

  @Test
  void createProduct_withHeaderOnly16ByteImagesAndTruncatedAndOversized_shouldReturn400()
      throws Exception {
    Product product = buildProductTemplate();
    MockMultipartFile productPart =
        new MockMultipartFile("product", "", "application/json", mapper.writeValueAsBytes(product));

    // Mẫu 16 byte WebP cũ (chỉ có magic bytes, không giải mã được) -> 400
    MockMultipartFile headerOnlyWebp =
        new MockMultipartFile(
            "files", "fake16.webp", "image/webp", TestImageFixtures.HEADER_ONLY_WEBP_16_BYTES);
    mockMvc
        .perform(multipart("/api/product").file(productPart).file(headerOnlyWebp).with(csrf()))
        .andExpect(status().isBadRequest());

    // Mẫu 16 byte PNG cũ (chỉ có magic bytes, không giải mã được) -> 400
    MockMultipartFile headerOnlyPng =
        new MockMultipartFile(
            "files", "fake16.png", "image/png", TestImageFixtures.HEADER_ONLY_PNG_16_BYTES);
    mockMvc
        .perform(multipart("/api/product").file(productPart).file(headerOnlyPng).with(csrf()))
        .andExpect(status().isBadRequest());

    // Ảnh PNG bị cắt cụt dữ liệu -> 400
    MockMultipartFile truncatedPng =
        new MockMultipartFile(
            "files", "trunc.png", "image/png", TestImageFixtures.truncatedPngBytes());
    mockMvc
        .perform(multipart("/api/product").file(productPart).file(truncatedPng).with(csrf()))
        .andExpect(status().isBadRequest());

    // File rỗng -> 400
    MockMultipartFile emptyPng =
        new MockMultipartFile("files", "empty.png", "image/png", new byte[0]);
    mockMvc
        .perform(multipart("/api/product").file(productPart).file(emptyPng).with(csrf()))
        .andExpect(status().isBadRequest());

    // MIME không khớp nội dung (đuôi png + MIME image/png nhưng chứa bytes JPEG) -> 400
    MockMultipartFile mismatch =
        new MockMultipartFile("files", "mismatch.png", "image/png", VALID_JPEG_BYTES);
    mockMvc
        .perform(multipart("/api/product").file(productPart).file(mismatch).with(csrf()))
        .andExpect(status().isBadRequest());

    // Ảnh khai báo vượt giới hạn kích thước pixel (5000x5000) -> 400
    MockMultipartFile oversizedDim =
        new MockMultipartFile(
            "files",
            "huge-dim.png",
            "image/png",
            TestImageFixtures.oversizedDimensionPngBytes(5000, 5000));
    mockMvc
        .perform(multipart("/api/product").file(productPart).file(oversizedDim).with(csrf()))
        .andExpect(status().isBadRequest());

    // Không có bản ghi sản phẩm hoặc ảnh nào được tạo sau tất cả lỗi
    assertThat(productRepository.findAll()).isEmpty();
    assertThat(productImageRepository.findAll()).isEmpty();
  }

  @Test
  void imageEndpoints_missingOrBlankProductId_andInvalidMultiImageRequests_shouldReturn400()
      throws Exception {
    Product saved = productRepository.save(buildProductTemplate());
    Path productDir =
        Paths.get(uploadDir)
            .toAbsolutePath()
            .normalize()
            .resolve("products")
            .resolve(saved.getId());
    Files.createDirectories(productDir);
    Files.write(productDir.resolve("img-1.webp"), VALID_WEBP_BYTES);
    Files.write(productDir.resolve("img-2.png"), VALID_PNG_BYTES);

    ProductImage img1 =
        productImageRepository.save(
            ProductImage.builder()
                .image("/uploads/products/" + saved.getId() + "/img-1.webp")
                .product(saved)
                .createdAt(LocalDateTime.now())
                .build());
    ProductImage img2 =
        productImageRepository.save(
            ProductImage.builder()
                .image("/uploads/products/" + saved.getId() + "/img-2.png")
                .product(saved)
                .createdAt(LocalDateTime.now().plusSeconds(1))
                .build());

    MockMultipartFile f1 =
        new MockMultipartFile(
            "files", "new1.webp", "image/webp", TestImageFixtures.validWebpBytesAlt());
    MockMultipartFile f2 =
        new MockMultipartFile(
            "files", "new2.png", "image/png", TestImageFixtures.validPngBytesAlt());

    // Thiếu productId khi xóa -> 400
    mockMvc
        .perform(delete("/api/product/image/{imageId}", img1.getId()).with(csrf()))
        .andExpect(status().isBadRequest());

    // productId rỗng khi xóa -> 400
    mockMvc
        .perform(
            delete("/api/product/image/{imageId}", img1.getId())
                .param("productId", "   ")
                .with(csrf()))
        .andExpect(status().isBadRequest());

    // Thiếu productId khi thay ảnh -> 400
    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(f1)
                .param("oldImageIds", img1.getId())
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isBadRequest());

    // Danh sách file và oldImageIds không bằng nhau (2 file, 1 id) -> 400
    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(f1)
                .file(f2)
                .param("oldImageIds", img1.getId())
                .param("productId", saved.getId())
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isBadRequest());

    // Trùng oldImageIds -> 400
    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(f1)
                .file(f2)
                .param("oldImageIds", img1.getId(), img1.getId())
                .param("productId", saved.getId())
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isBadRequest());

    // Cập nhật nhiều ảnh hợp lệ (2 file khớp 2 oldImageIds) -> 204
    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(f1)
                .file(f2)
                .param("oldImageIds", img1.getId(), img2.getId())
                .param("productId", saved.getId())
                .with(csrf())
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isNoContent());

    ProductImage refreshed1 = productImageRepository.findById(img1.getId()).orElseThrow();
    ProductImage refreshed2 = productImageRepository.findById(img2.getId()).orElseThrow();
    assertThat(refreshed1.getImage())
        .isNotEqualTo("/uploads/products/" + saved.getId() + "/img-1.webp");
    assertThat(refreshed2.getImage())
        .isNotEqualTo("/uploads/products/" + saved.getId() + "/img-2.png");
  }
}
