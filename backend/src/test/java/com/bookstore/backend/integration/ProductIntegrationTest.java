package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.*;
import com.bookstore.backend.repository.*;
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

  @Test
  void createProduct_withMultipart_shouldReturnOk_andSaveImages() throws Exception {
    Product product = buildProductTemplate();

    String jsonProduct = mapper.writeValueAsString(product);
    MockMultipartFile productPart =
        new MockMultipartFile("product", "", "application/json", jsonProduct.getBytes());
    MockMultipartFile imagePart =
        new MockMultipartFile("files", "product.webp", "image/webp", "fake-webp-bytes".getBytes());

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
    assertThat(Files.exists(img)).isFalse();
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
        new MockMultipartFile("files", "img-old.webp", "image/webp", "newcontent".getBytes());

    mockMvc
        .perform(
            multipart("/api/product/image")
                .file(newImage)
                .param("oldImageIds", img.getId())
                .with(csrf())
                .with(
                    request -> {
                      request.setMethod("PUT");
                      return request;
                    }))
        .andExpect(status().isNoContent());

    assertThat(Files.readString(imgFile)).isEqualTo("newcontent");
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
        .perform(delete("/api/product/image/{imageId}", img1.getId()).with(csrf()))
        .andExpect(status().isNoContent());

    assertThat(productImageRepository.findById(img1.getId())).isEmpty();
    assertThat(Files.exists(imgFile1)).isFalse();

    // Không cho xóa ảnh cuối cùng của sản phẩm đang kinh doanh
    mockMvc
        .perform(delete("/api/product/image/{imageId}", img2.getId()).with(csrf()))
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
  }
}
