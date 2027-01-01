package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.Address;
import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Cart;
import com.bookstore.backend.entities.CartItem;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Payment;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.AddressRepository;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.OrderDetailRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductImageRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.security.UserRole;
import com.bookstore.backend.service.MomoService;
import com.bookstore.backend.utils.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAuthorizationIntegrationTest {

  @Value("${jwt.secret}")
  private String jwtSecret;

  @Value("${app.upload-dir}")
  private String uploadDir;

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper mapper;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private JwtUtils jwtUtils;

  @Autowired private UserRepository userRepository;
  @Autowired private AddressRepository addressRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private ProductImageRepository productImageRepository;
  @Autowired private CartRepository cartRepository;
  @Autowired private CartItemRepository cartItemRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private OrderDetailRepository orderDetailRepository;
  @Autowired private PaymentRepository paymentRepository;

  @MockBean private MomoService momoService;

  private User admin;
  private User salesStaff;
  private User warehouseStaff;
  private User customerA;
  private User customerB;

  private String adminBearer;
  private String salesBearer;
  private String warehouseBearer;
  private String customerABearer;
  private String customerBBearer;

  private Category category;
  private Brand brand;
  private Product product;
  private Address addressB;
  private CartItem cartItemB;
  private Order orderB;
  private Order momoOrderB;

  private Path sampleImageFile;

  private void cleanDatabase() {
    paymentRepository.deleteAll();
    orderDetailRepository.deleteAll();
    orderRepository.deleteAll();
    cartItemRepository.deleteAll();
    cartRepository.deleteAll();
    addressRepository.deleteAll();
    productImageRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    brandRepository.deleteAll();
    userRepository.deleteAll();
  }

  @BeforeEach
  void setup() throws Exception {
    cleanDatabase();

    String encodedPass = passwordEncoder.encode("GocBut-T04-Test!");

    admin =
        userRepository.save(
            User.builder()
                .fullname("Admin Góc Bút")
                .email("admin.t04@gocbut.vn")
                .password(encodedPass)
                .role(UserRole.ADMIN.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    salesStaff =
        userRepository.save(
            User.builder()
                .fullname("Nhân viên bán hàng")
                .email("sales.t04@gocbut.vn")
                .password(encodedPass)
                .role(UserRole.SALES_STAFF.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    warehouseStaff =
        userRepository.save(
            User.builder()
                .fullname("Nhân viên kho")
                .email("warehouse.t04@gocbut.vn")
                .password(encodedPass)
                .role(UserRole.WAREHOUSE_STAFF.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    customerA =
        userRepository.save(
            User.builder()
                .fullname("Khách Hàng A")
                .email("customer.a@gocbut.vn")
                .password(encodedPass)
                .role(UserRole.CUSTOMER.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    customerB =
        userRepository.save(
            User.builder()
                .fullname("Khách Hàng B")
                .email("customer.b@gocbut.vn")
                .password(encodedPass)
                .role(UserRole.CUSTOMER.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    adminBearer = "Bearer " + jwtUtils.generateToken(admin);
    salesBearer = "Bearer " + jwtUtils.generateToken(salesStaff);
    warehouseBearer = "Bearer " + jwtUtils.generateToken(warehouseStaff);
    customerABearer = "Bearer " + jwtUtils.generateToken(customerA);
    customerBBearer = "Bearer " + jwtUtils.generateToken(customerB);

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

    product =
        productRepository.save(
            Product.builder()
                .name("Bút gel xanh 0,5 mm")
                .slug("but-gel-xanh-0-5-mm")
                .saleUnit("cây")
                .specification("1 bút bấm, mực xanh")
                .description("Bút gel viết êm")
                .price(10000L)
                .discount(1000L)
                .stock(80)
                .status(1)
                .brand(brand)
                .category(category)
                .createdAt(LocalDateTime.now())
                .build());

    Path imgDir =
        Paths.get(uploadDir)
            .toAbsolutePath()
            .normalize()
            .resolve("products")
            .resolve(product.getId());
    Files.createDirectories(imgDir);
    sampleImageFile = imgDir.resolve("sample.webp");
    Files.writeString(sampleImageFile, "fake-webp");

    productImageRepository.save(
        ProductImage.builder()
            .image("/uploads/products/" + product.getId() + "/sample.webp")
            .product(product)
            .createdAt(LocalDateTime.now())
            .build());

    addressB =
        addressRepository.save(
            Address.builder()
                .fullname("Khách Hàng B")
                .phone("0909222333")
                .speaddress("456 Hai Bà Trưng")
                .ward("Phường Bến Nghé")
                .city("TP.HCM")
                .user(customerB)
                .build());

    Cart cartB =
        cartRepository.save(Cart.builder().user(customerB).createdAt(LocalDateTime.now()).build());
    cartItemB =
        cartItemRepository.save(
            CartItem.builder().cart(cartB).product(product).quantity(2).build());

    orderB =
        Order.builder()
            .orderCode("ORDB01")
            .fullname("Khách Hàng B")
            .phone("0909222333")
            .speaddress("456 Hai Bà Trưng")
            .ward("Phường Bến Nghé")
            .city("TP.HCM")
            .paymethod("cod")
            .status(0)
            .total(18000L)
            .user(customerB)
            .createdAt(LocalDateTime.now())
            .build();
    OrderDetail detailB =
        OrderDetail.builder()
            .order(orderB)
            .product(product)
            .productName(product.getName())
            .saleUnit(product.getSaleUnit())
            .specification(product.getSpecification())
            .price(10000L)
            .discount(1000L)
            .quantity(2)
            .build();
    orderB.setItems(List.of(detailB));
    orderB = orderRepository.save(orderB);

    momoOrderB =
        orderRepository.save(
            Order.builder()
                .orderCode("MOMOB1")
                .fullname("Khách Hàng B")
                .phone("0909222333")
                .speaddress("456 Hai Bà Trưng")
                .ward("Phường Bến Nghé")
                .city("TP.HCM")
                .paymethod("momo")
                .status(-1)
                .total(9000L)
                .user(customerB)
                .createdAt(LocalDateTime.now())
                .build());

    paymentRepository.save(
        Payment.builder()
            .order(orderB)
            .paymethod("cod")
            .transactionId("TX-T04")
            .amount(18000L)
            .status(1)
            .build());
  }

  @AfterEach
  void tearDown() throws Exception {
    cleanDatabase();
    if (sampleImageFile != null) {
      Files.deleteIfExists(sampleImageFile);
    }
  }

  // =========================================================================
  // A. AUTHENTICATION TESTS
  // =========================================================================

  @Test
  void registerCustomer_forcesCustomerRoleAndNeverLeaksPassword() throws Exception {
    // Gửi kèm trường role=0 giả mạo nhưng backend chỉ nhận RegisterRequest và luôn gán role=3
    String payload =
        """
        {
          "fullname": "Khách Mới",
          "email": "khachmoi@gocbut.vn",
          "password": "Password123",
          "role": 0,
          "status": 0
        }
        """;

    MvcResult result =
        mockMvc
            .perform(
                post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("khachmoi@gocbut.vn"))
            .andExpect(jsonPath("$.role").value(UserRole.CUSTOMER.getCode()))
            .andExpect(jsonPath("$.status").value(1))
            .andExpect(jsonPath("$.password").doesNotExist())
            .andReturn();

    String body = result.getResponse().getContentAsString();
    assertThat(body).doesNotContain("Password123").doesNotContain("$2a$").doesNotContain("$2b$");

    User saved = userRepository.findByEmail("khachmoi@gocbut.vn").orElseThrow();
    assertThat(saved.getRole()).isEqualTo(UserRole.CUSTOMER.getCode());
    assertThat(saved.getStatus()).isEqualTo(1);
    assertThat(passwordEncoder.matches("Password123", saved.getPassword())).isTrue();

    // Email trùng bị từ chối 400
    mockMvc
        .perform(
            post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isBadRequest());

    // Dữ liệu không hợp lệ bị từ chối 400
    mockMvc
        .perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullname\":\"\",\"email\":\"bad\",\"password\":\"123\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void tokenValidation_expiredInvalidMissingLockedAndRoleChangeFromDb() throws Exception {
    // 1. Không có token -> 401 trên API bảo vệ
    mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/cart/me")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/user/me")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/order")).andExpect(status().isUnauthorized());

    // 2. Token sai chữ ký / rác -> 401
    mockMvc
        .perform(get("/api/auth/me").header("Authorization", "Bearer invalid.jwt.token"))
        .andExpect(status().isUnauthorized());

    // 3. Token hết hạn -> 401
    String expiredToken =
        Jwts.builder()
            .setSubject(customerA.getId())
            .claim("email", customerA.getEmail())
            .claim("role", customerA.getRole())
            .setIssuedAt(new Date(System.currentTimeMillis() - 120_000))
            .setExpiration(new Date(System.currentTimeMillis() - 60_000))
            .signWith(
                Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)),
                SignatureAlgorithm.HS256)
            .compact();

    mockMvc
        .perform(get("/api/auth/me").header("Authorization", "Bearer " + expiredToken))
        .andExpect(status().isUnauthorized());

    // 4. Token hợp lệ -> 200 & không chứa mật khẩu
    String meBody =
        mockMvc
            .perform(get("/api/auth/me").header("Authorization", customerABearer))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("customer.a@gocbut.vn"))
            .andExpect(jsonPath("$.role").value(3))
            .andExpect(jsonPath("$.password").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(meBody).doesNotContain("$2a$").doesNotContain("password");

    // 5. Thay đổi role trong DB -> quyền có hiệu lực ngay trên token cũ mà không cần cấp token mới
    salesStaff.setRole(UserRole.WAREHOUSE_STAFF.getCode());
    userRepository.save(salesStaff);

    mockMvc
        .perform(get("/api/order").header("Authorization", salesBearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            patch("/api/product/stock/{id}", product.getId())
                .header("Authorization", salesBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":95}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(95));

    // 6. Khóa tài khoản SAU KHI đã cấp token -> token cũ bị từ chối 401 ngay lập tức
    customerA.setStatus(0);
    userRepository.save(customerA);

    mockMvc
        .perform(get("/api/auth/me").header("Authorization", customerABearer))
        .andExpect(status().isUnauthorized());
    mockMvc
        .perform(get("/api/cart/me").header("Authorization", customerABearer))
        .andExpect(status().isUnauthorized());
  }

  // =========================================================================
  // B. AUTHORIZATION MATRIX (GUEST + 4 ROLES + DEFAULT DENY)
  // =========================================================================

  @Test
  void guestAccess_publicCatalogAndImagesAllowed_protectedAndUnknownDenied() throws Exception {
    mockMvc.perform(get("/api/category/active")).andExpect(status().isOk());
    mockMvc.perform(get("/api/brand/all")).andExpect(status().isOk());
    mockMvc.perform(get("/api/product/active")).andExpect(status().isOk());
    mockMvc.perform(get("/api/product/active/discount")).andExpect(status().isOk());
    mockMvc.perform(get("/api/product/active/category/but-viet")).andExpect(status().isOk());
    mockMvc.perform(get("/api/product/active/bestseller")).andExpect(status().isOk());
    mockMvc.perform(get("/api/product/slug/but-gel-xanh-0-5-mm")).andExpect(status().isOk());
    mockMvc
        .perform(get("/uploads/products/" + product.getId() + "/sample.webp"))
        .andExpect(status().isOk());

    // Endpoint chưa đăng nhập phải trả 401
    mockMvc.perform(get("/api/product")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/order/statistics")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/payment")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/user/customer")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/unknown-endpoint")).andExpect(status().isUnauthorized());
  }

  @Test
  void roleMatrix_adminSalesWarehouseCustomerEnforced() throws Exception {
    // --- ADMIN (0) ---
    mockMvc
        .perform(get("/api/user/customer").header("Authorization", adminBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/product").header("Authorization", adminBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/order").header("Authorization", adminBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/payment").header("Authorization", adminBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/order/statistics").header("Authorization", adminBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            patch("/api/product/stock/{id}", product.getId())
                .header("Authorization", adminBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":77}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(77));
    // Endpoint chưa khai báo vẫn bị từ chối (default denyAll -> 403 khi đã đăng nhập)
    mockMvc
        .perform(get("/api/not-declared-route").header("Authorization", adminBearer))
        .andExpect(status().isForbidden());

    // --- SALES_STAFF (1) ---
    mockMvc
        .perform(get("/api/product").header("Authorization", salesBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/order").header("Authorization", salesBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            put("/api/order/{id}", orderB.getId())
                .header("Authorization", salesBearer)
                .param("status", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(1));
    mockMvc
        .perform(get("/api/payment").header("Authorization", salesBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/user/me").header("Authorization", salesBearer))
        .andExpect(status().isOk());
    // SALES_STAFF bị chặn: quản lý user, sửa sản phẩm, sửa tồn kho, xem doanh thu
    mockMvc
        .perform(get("/api/user/customer").header("Authorization", salesBearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/order/statistics").header("Authorization", salesBearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            patch("/api/product/stock/{id}", product.getId())
                .header("Authorization", salesBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":50}"))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            patch("/api/product/status/{id}", product.getId())
                .header("Authorization", salesBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":0}"))
        .andExpect(status().isForbidden());

    // --- WAREHOUSE_STAFF (2) ---
    mockMvc
        .perform(get("/api/product").header("Authorization", warehouseBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(get("/api/product/{id}", product.getId()).header("Authorization", warehouseBearer))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            patch("/api/product/stock/{id}", product.getId())
                .header("Authorization", warehouseBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":65}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.stock").value(65));
    mockMvc
        .perform(get("/api/user/me").header("Authorization", warehouseBearer))
        .andExpect(status().isOk());
    // WAREHOUSE_STAFF bị chặn: sửa toàn bộ sản phẩm (giá/tên), ẩn/xóa sản phẩm, đơn hàng, doanh
    // thu,
    // user
    MockMultipartFile productPart =
        new MockMultipartFile(
            "product",
            "",
            "application/json",
            "{\"name\":\"Đổi tên\",\"price\":999999}".getBytes(StandardCharsets.UTF_8));
    mockMvc
        .perform(
            multipart("/api/product/{id}", product.getId())
                .file(productPart)
                .header("Authorization", warehouseBearer)
                .with(
                    req -> {
                      req.setMethod("PUT");
                      return req;
                    }))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            patch("/api/product/status/{id}", product.getId())
                .header("Authorization", warehouseBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":0}"))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            delete("/api/product/{id}", product.getId()).header("Authorization", warehouseBearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/order").header("Authorization", warehouseBearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/order/statistics").header("Authorization", warehouseBearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/payment").header("Authorization", warehouseBearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/user/customer").header("Authorization", warehouseBearer))
        .andExpect(status().isForbidden());

    // --- CUSTOMER (3) ---
    mockMvc
        .perform(get("/api/product").header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/order").header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            put("/api/order/{id}", orderB.getId())
                .header("Authorization", customerABearer)
                .param("status", "3"))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/order/statistics").header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/payment").header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(get("/api/user/customer").header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            patch("/api/product/stock/{id}", product.getId())
                .header("Authorization", customerABearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":1}"))
        .andExpect(status().isForbidden());
  }

  // =========================================================================
  // C. OWNERSHIP ISOLATION, SELF-PROFILE GUARD & MOMO PROTECTION
  // =========================================================================

  @Test
  void ownershipIsolation_customerACannotAccessOrModifyCustomerBResources() throws Exception {
    // 1. Address của B: A không đọc/tạo hộ/sửa/xóa được (403)
    mockMvc
        .perform(
            get("/api/address/{userId}", customerB.getId())
                .header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            post("/api/address")
                .header("Authorization", customerABearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    mapper.writeValueAsString(
                        Map.of(
                            "fullname", "Giả mạo",
                            "phone", "0909111222",
                            "speaddress", "1 ABC",
                            "ward", "W",
                            "city", "HCM",
                            "userId", customerB.getId()))))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            put("/api/address/{id}", addressB.getId())
                .header("Authorization", customerABearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    mapper.writeValueAsString(
                        Map.of(
                            "fullname", "Hack",
                            "phone", "0909111222",
                            "speaddress", "1 ABC",
                            "ward", "W",
                            "city", "HCM"))))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            delete("/api/address/{id}", addressB.getId()).header("Authorization", customerABearer))
        .andExpect(status().isForbidden());

    // B không được chuyển chủ sở hữu địa chỉ của mình sang A
    mockMvc
        .perform(
            put("/api/address/{id}", addressB.getId())
                .header("Authorization", customerBBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    mapper.writeValueAsString(
                        Map.of(
                            "fullname", "Khách Hàng B",
                            "phone", "0909222333",
                            "speaddress", "456 Hai Bà Trưng",
                            "ward", "Phường Bến Nghé",
                            "city", "TP.HCM",
                            "userId", customerA.getId()))))
        .andExpect(status().isForbidden());

    // B đọc địa chỉ của chính mình -> 200 và KHÔNG lộ password
    String addrJson =
        mockMvc
            .perform(get("/api/address/me").header("Authorization", customerBBearer))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(addressB.getId()))
            .andExpect(jsonPath("$[0].user").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(addrJson).doesNotContain("password").doesNotContain("$2a$");

    // 2. Cart của B: A không đọc/thêm hộ/sửa/xóa được (403)
    mockMvc
        .perform(
            get("/api/cart/{userId}", customerB.getId()).header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            post("/api/cart")
                .header("Authorization", customerABearer)
                .param("userId", customerB.getId())
                .param("productId", product.getId())
                .param("quantity", "1"))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            put("/api/cart/item/{id}", cartItemB.getId())
                .header("Authorization", customerABearer)
                .param("quantity", "5"))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            delete("/api/cart/item/{id}", cartItemB.getId())
                .header("Authorization", customerABearer))
        .andExpect(status().isForbidden());

    // 3. Order của B: A không đọc/tạo hộ/hủy/tạo QR MoMo hộ được (403)
    mockMvc
        .perform(get("/api/order/{id}", orderB.getId()).header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            get("/api/order/user/{userId}", customerB.getId())
                .header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            get("/api/order/user/{userId}/{code}", customerB.getId(), orderB.getOrderCode())
                .header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            patch("/api/order/me/{id}/cancel", orderB.getId())
                .header("Authorization", customerABearer))
        .andExpect(status().isForbidden());
    mockMvc
        .perform(
            post("/api/payment/momo/qr/{orderCode}", momoOrderB.getOrderCode())
                .header("Authorization", customerABearer))
        .andExpect(status().isForbidden());

    // 4. Customer B tự hủy đơn COD chờ xác nhận của chính mình -> thành công & hoàn kho (80 -> 82)
    mockMvc
        .perform(
            patch("/api/order/me/{id}/cancel", orderB.getId())
                .header("Authorization", customerBBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(4));
    assertThat(productRepository.findById(product.getId()).orElseThrow().getStock()).isEqualTo(82);

    // 5. Redirect MoMo giả mạo resultCode=0 KHÔNG được đánh dấu đơn đã thanh toán
    mockMvc
        .perform(
            get("/api/payment/momo/redirect")
                .param("resultCode", "0")
                .param("orderId", momoOrderB.getOrderCode())
                .param("transId", "FAKE-TX-999"))
        .andExpect(status().isFound())
        .andExpect(
            header()
                .string(
                    "Location",
                    "http://localhost:5173/order-result?result=pending&orderCode="
                        + momoOrderB.getOrderCode()));

    Order momoAfterRedirect = orderRepository.findById(momoOrderB.getId()).orElseThrow();
    assertThat(momoAfterRedirect.getStatus()).isEqualTo(-1);

    // 6. Customer A cập nhật hồ sơ cá nhân với trường role=0, status=0 giả mạo -> role & status vẫn
    // giữ nguyên
    String profileJson =
        mockMvc
            .perform(
                put("/api/user/me")
                    .header("Authorization", customerABearer)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {
                          "fullname": "Khách Hàng A Đổi Tên",
                          "email": "customer.a@gocbut.vn",
                          "role": 0,
                          "status": 0
                        }
                        """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fullname").value("Khách Hàng A Đổi Tên"))
            .andExpect(jsonPath("$.role").value(UserRole.CUSTOMER.getCode()))
            .andExpect(jsonPath("$.status").value(1))
            .andExpect(jsonPath("$.password").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat(profileJson).doesNotContain("$2a$").doesNotContain("password");

    User updatedA = userRepository.findById(customerA.getId()).orElseThrow();
    assertThat(updatedA.getRole()).isEqualTo(UserRole.CUSTOMER.getCode());
    assertThat(updatedA.getStatus()).isEqualTo(1);
  }
}
