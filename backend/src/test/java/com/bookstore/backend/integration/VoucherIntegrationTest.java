package com.bookstore.backend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.dto.CreateOrderItemRequest;
import com.bookstore.backend.dto.CreateOrderRequest;
import com.bookstore.backend.dto.MomoRequest;
import com.bookstore.backend.dto.MomoResponse;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.dto.VoucherRequest;
import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.entities.Voucher;
import com.bookstore.backend.entities.VoucherDiscountType;
import com.bookstore.backend.entities.VoucherUsage;
import com.bookstore.backend.entities.VoucherUsageStatus;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.repository.VoucherRepository;
import com.bookstore.backend.repository.VoucherUsageRepository;
import com.bookstore.backend.service.MomoService;
import com.bookstore.backend.service.OrderService;
import com.bookstore.backend.utils.JwtUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VoucherIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private UserRepository userRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private PaymentRepository paymentRepository;
  @Autowired private VoucherRepository voucherRepository;
  @Autowired private VoucherUsageRepository voucherUsageRepository;
  @Autowired private OrderService orderService;
  @Autowired private MomoService momoService;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private JwtUtils jwtUtils;

  private User adminUser;
  private User salesUser;
  private User warehouseUser;
  private User customer1;
  private Product prodPaper;
  private Product prodLimited;
  private Voucher voucher10;
  private String adminToken;
  private String salesToken;
  private String warehouseToken;
  private String cust1Token;
  private Object origMomoRestTemplate;
  private Object origMomoPartnerCode;
  private Object origMomoAccessKey;
  private Object origMomoSecretKey;

  @BeforeEach
  void setUp() throws Exception {
    origMomoRestTemplate = getField(momoService, "restTemplate");
    origMomoPartnerCode = getField(momoService, "partnerCode");
    origMomoAccessKey = getField(momoService, "accessKey");
    origMomoSecretKey = getField(momoService, "secretKey");

    cleanDatabase();

    adminUser = saveUser("adm-v@gocbut.example", "Admin V", 0);
    salesUser = saveUser("sal-v@gocbut.example", "Sales V", 1);
    warehouseUser = saveUser("wh-v@gocbut.example", "Warehouse V", 2);
    customer1 = saveUser("c1-v@gocbut.example", "Customer 1", 3);

    adminToken = "Bearer " + jwtUtils.generateToken(adminUser);
    salesToken = "Bearer " + jwtUtils.generateToken(salesUser);
    warehouseToken = "Bearer " + jwtUtils.generateToken(warehouseUser);
    cust1Token = "Bearer " + jwtUtils.generateToken(customer1);

    Category cat =
        categoryRepository.save(Category.builder().name("Giấy").slug("giay-v").status(1).build());
    Brand brand = brandRepository.save(Brand.builder().name("Nếp Giấy").slug("nep-giay-v").build());

    // Effective price: 100.000 - 20.000 = 80.000đ
    prodPaper =
        productRepository.save(
            Product.builder()
                .name("Giấy A4 cao cấp")
                .slug("giay-a4-cao-cap-v")
                .saleUnit("ram")
                .specification("500 tờ")
                .description("Giấy in")
                .price(100_000L)
                .discount(20_000L)
                .stock(20)
                .status(1)
                .category(cat)
                .brand(brand)
                .build());

    prodLimited =
        productRepository.save(
            Product.builder()
                .name("Hộp bút giới hạn")
                .slug("hop-but-gioi-han-v")
                .saleUnit("hộp")
                .specification("1 hộp")
                .description("Hộp bút")
                .price(50_000L)
                .discount(0L)
                .stock(2)
                .status(1)
                .category(cat)
                .brand(brand)
                .build());

    voucher10 =
        voucherRepository.save(
            Voucher.builder()
                .code("GOCBUT10")
                .name("Ưu đãi 10%")
                .discountType(VoucherDiscountType.PERCENTAGE)
                .discountValue(10L)
                .minOrderAmount(100_000L)
                .maxDiscountAmount(50_000L)
                .usageLimit(10)
                .perUserLimit(1)
                .usedCount(0)
                .startAt(LocalDateTime.now().minusDays(1))
                .endAt(LocalDateTime.now().plusDays(30))
                .active(true)
                .build());
  }

  private User saveUser(String email, String fullname, int role) {
    return userRepository.save(
        User.builder()
            .email(email)
            .fullname(fullname)
            .password(passwordEncoder.encode("Secret123!"))
            .role(role)
            .status(1)
            .build());
  }

  // Cases 16, 21, 22, 29: Checkout COD có voucher (80k x 3 = 240k, giảm 24k -> 216k),
  // hủy COD hoàn lượt 1 lần, hủy lặp 409 không hoàn 2 lần, Dashboard tính đúng sau voucher!
  @Test
  void codWithVoucher_cancelRestoresOnce_andDashboardCountsAfterVoucher() throws Exception {
    CreateOrderRequest req =
        CreateOrderRequest.builder()
            .fullname("Khách Một")
            .phone("0912345678")
            .speaddress("12 Lê Lợi")
            .city("Thành phố Hồ Chí Minh")
            .ward("Phường Sài Gòn")
            .paymethod("cod")
            .voucherCode("gocbut10")
            .expectedTotal(216_000L)
            .items(
                List.of(
                    CreateOrderItemRequest.builder()
                        .productId(prodPaper.getId())
                        .quantity(3)
                        .build()))
            .build();

    String json =
        mockMvc
            .perform(
                post("/api/order/me")
                    .header("Authorization", cust1Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subtotal").value(240_000))
            .andExpect(jsonPath("$.voucherCode").value("GOCBUT10"))
            .andExpect(jsonPath("$.voucherDiscount").value(24_000))
            .andExpect(jsonPath("$.total").value(216_000))
            .andReturn()
            .getResponse()
            .getContentAsString();

    OrderDTO created = objectMapper.readValue(json, OrderDTO.class);
    assertEquals(1, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
    assertEquals(17, productRepository.findById(prodPaper.getId()).orElseThrow().getStock());

    // Khách hủy đơn COD -> hoàn kho & hoàn lượt voucher đúng 1 lần
    mockMvc
        .perform(
            patch("/api/order/me/" + created.getId() + "/cancel")
                .header("Authorization", cust1Token))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(4));

    assertEquals(0, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
    assertEquals(20, productRepository.findById(prodPaper.getId()).orElseThrow().getStock());
    VoucherUsage usageAfterCancel =
        voucherUsageRepository.findByOrder_Id(created.getId()).orElseThrow();
    assertEquals(VoucherUsageStatus.REFUNDED, usageAfterCancel.getStatus());

    // Hủy lặp -> 409 và không trừ usedCount âm
    mockMvc
        .perform(
            patch("/api/order/me/" + created.getId() + "/cancel")
                .header("Authorization", cust1Token))
        .andExpect(status().isConflict());
    assertEquals(0, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());

    // Khách đặt lại lần 2 bằng chính voucher vừa được hoàn -> giao thành công (status=3) ->
    // Dashboard ghi nhận doanh thu 216.000đ (sau voucher) & sản lượng 3
    String json2 =
        mockMvc
            .perform(
                post("/api/order/me")
                    .header("Authorization", cust1Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    OrderDTO order2 = objectMapper.readValue(json2, OrderDTO.class);

    mockMvc
        .perform(
            put("/api/order/" + order2.getId() + "?status=1").header("Authorization", adminToken))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            put("/api/order/" + order2.getId() + "?status=2").header("Authorization", adminToken))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            put("/api/order/" + order2.getId() + "?status=3").header("Authorization", adminToken))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/api/order/statistics").header("Authorization", adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalRevenue").value(216_000))
        .andExpect(jsonPath("$.totalSoldQuantity").value(3));

    // Đơn đã giao thành công chuyển sang trả hàng (3 -> 5): KHÔNG tự cấp lại lượt voucher!
    mockMvc
        .perform(
            put("/api/order/" + order2.getId() + "?status=5").header("Authorization", adminToken))
        .andExpect(status().isOk());
    assertEquals(1, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
    assertEquals(
        VoucherUsageStatus.USED,
        voucherUsageRepository.findByOrder_Id(order2.getId()).orElseThrow().getStatus());
  }

  // Cases 17, 19, 20, 28: Checkout không voucher, chặn expectedTotal lệch, rollback khi thiếu kho,
  // đơn cũ không voucher vẫn hiển thị đúng
  @Test
  void codWithoutVoucher_tamperedExpectedTotal_andRollbackOnInsufficientStock() throws Exception {
    // 1. Checkout không voucher
    CreateOrderRequest noVoucher =
        CreateOrderRequest.builder()
            .fullname("Khách Không Mã")
            .phone("0912345678")
            .speaddress("12 Lê Lợi")
            .city("Hà Nội")
            .ward("Phường Hoàn Kiếm")
            .paymethod("cod")
            .items(
                List.of(
                    CreateOrderItemRequest.builder()
                        .productId(prodPaper.getId())
                        .quantity(2)
                        .build()))
            .build();
    mockMvc
        .perform(
            post("/api/order/me")
                .header("Authorization", cust1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(noVoucher)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.subtotal").value(160_000))
        .andExpect(jsonPath("$.voucherDiscount").value(0))
        .andExpect(jsonPath("$.total").value(160_000));

    // 2. Client gửi expectedTotal giả thấp hơn số backend tính -> 409 & rollback voucher + stock
    int stockBeforeTamper = productRepository.findById(prodPaper.getId()).orElseThrow().getStock();
    CreateOrderRequest tampered =
        CreateOrderRequest.builder()
            .fullname("Khách Giả Giá")
            .phone("0912345678")
            .speaddress("12 Lê Lợi")
            .city("Hà Nội")
            .ward("Phường Hoàn Kiếm")
            .paymethod("cod")
            .voucherCode("GOCBUT10")
            .expectedTotal(100_000L) // Thực tế 160k - 16k = 144k
            .items(
                List.of(
                    CreateOrderItemRequest.builder()
                        .productId(prodPaper.getId())
                        .quantity(2)
                        .build()))
            .build();
    mockMvc
        .perform(
            post("/api/order/me")
                .header("Authorization", cust1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tampered)))
        .andExpect(status().isConflict());
    assertEquals(
        stockBeforeTamper, productRepository.findById(prodPaper.getId()).orElseThrow().getStock());
    assertEquals(0, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());

    // 3. Rollback khi sản phẩm thứ 2 vượt tồn kho (prodLimited chỉ còn 2, đặt 5)
    CreateOrderRequest oosFail =
        CreateOrderRequest.builder()
            .fullname("Rollback")
            .phone("0912345678")
            .speaddress("12 Lê Lợi")
            .city("Hà Nội")
            .ward("Phường Hoàn Kiếm")
            .paymethod("cod")
            .voucherCode("GOCBUT10")
            .items(
                List.of(
                    CreateOrderItemRequest.builder()
                        .productId(prodPaper.getId())
                        .quantity(2)
                        .build(),
                    CreateOrderItemRequest.builder()
                        .productId(prodLimited.getId())
                        .quantity(5)
                        .build()))
            .build();
    mockMvc
        .perform(
            post("/api/order/me")
                .header("Authorization", cust1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(oosFail)))
        .andExpect(status().isBadRequest());
    assertEquals(
        stockBeforeTamper, productRepository.findById(prodPaper.getId()).orElseThrow().getStock());
    assertEquals(0, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
    assertEquals(0, voucherUsageRepository.count());
  }

  // Cases 25, 26, 27: MoMo nhận số tiền đã giảm, giữ lượt RESERVED, IPN chuyển USED idempotent,
  // và cleanupUnpaidOrders giải phóng lượt RESERVED khi hết hạn
  @Test
  void momoVoucherLifecycle_reserveConfirmIdempotentAndCleanupRelease() throws Exception {
    // Tạo đơn MoMo có voucher: 240k - 24k = 216k
    CreateOrderRequest momoOrderReq =
        CreateOrderRequest.builder()
            .fullname("Khách MoMo")
            .phone("0912345678")
            .speaddress("12 Lê Lợi")
            .city("Hà Nội")
            .ward("Phường Hoàn Kiếm")
            .paymethod("momo")
            .voucherCode("GOCBUT10")
            .expectedTotal(216_000L)
            .items(
                List.of(
                    CreateOrderItemRequest.builder()
                        .productId(prodPaper.getId())
                        .quantity(3)
                        .build()))
            .build();

    OrderDTO momoOrder = orderService.createOrder(momoOrderReq, customer1.getId());
    assertEquals(-1, momoOrder.getStatus());
    assertEquals(216_000L, momoOrder.getTotal());
    assertEquals(1, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
    assertEquals(
        VoucherUsageStatus.RESERVED,
        voucherUsageRepository.findByOrder_Id(momoOrder.getId()).orElseThrow().getStatus());

    // Mock RestTemplate trên MomoService để kiểm tra amount gửi sang MoMo đúng là 216000
    RestTemplate mockRt = mock(RestTemplate.class);
    when(mockRt.postForObject(anyString(), any(MomoRequest.class), eq(MomoResponse.class)))
        .thenReturn(MomoResponse.builder().payUrl("https://mock.momo/pay").build());
    setField(momoService, "partnerCode", "MOCK_PARTNER");
    setField(momoService, "accessKey", "MOCK_ACCESS");
    setField(momoService, "secretKey", "MOCK_SECRET");
    setField(momoService, "restTemplate", mockRt);

    MomoResponse momoRes = momoService.createPayment(momoOrder);
    assertNotNull(momoRes.getPayUrl());
    ArgumentCaptor<MomoRequest> captor = ArgumentCaptor.forClass(MomoRequest.class);
    org.mockito.Mockito.verify(mockRt)
        .postForObject(anyString(), captor.capture(), eq(MomoResponse.class));
    assertEquals("216000", captor.getValue().getAmount());

    // IPN thành công -> chuyển RESERVED -> USED, usedCount vẫn = 1 (không cộng đôi)
    Map<String, Object> ipnPayload =
        Map.of(
            "partnerCode", "MOCK_PARTNER",
            "orderId", momoOrder.getOrderCode(),
            "transId", "TRANS_99001",
            "amount", "216000",
            "resultCode", "0");
    assertTrue(momoService.handleSuccessfulPayment(ipnPayload));
    assertEquals(1, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
    assertEquals(
        VoucherUsageStatus.USED,
        voucherUsageRepository.findByOrder_Id(momoOrder.getId()).orElseThrow().getStatus());

    // IPN lặp cùng transId -> idempotent, không tăng lượt
    assertTrue(momoService.handleSuccessfulPayment(ipnPayload));
    assertEquals(1, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());

    // Đơn MoMo thứ 2 quá hạn 90 phút -> cleanupUnpaidOrders giải phóng lượt RESERVED & xóa đơn
    voucher10 = voucherRepository.findById(voucher10.getId()).orElseThrow();
    voucher10.setPerUserLimit(5);
    voucherRepository.save(voucher10);

    OrderDTO expiredMomo = orderService.createOrder(momoOrderReq, customer1.getId());
    assertEquals(2, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
    Order rawExpired = orderRepository.findById(expiredMomo.getId()).orElseThrow();
    rawExpired.setCreatedAt(LocalDateTime.now().minusMinutes(120));
    orderRepository.save(rawExpired);

    orderService.cleanupUnpaidOrders();
    assertFalse(orderRepository.existsById(expiredMomo.getId()));
    assertEquals(1, voucherRepository.findById(voucher10.getId()).orElseThrow().getUsedCount());
  }

  // Cases 30, 31: Phân quyền RBAC chặt chẽ ở backend
  @Test
  void voucherRbac_enforcedStrictlyForAllFourRoles() throws Exception {
    VoucherRequest req =
        VoucherRequest.builder()
            .code("RBACTEST")
            .name("RBAC")
            .discountType("FIXED_AMOUNT")
            .discountValue(10_000L)
            .minOrderAmount(50_000L)
            .usageLimit(10)
            .perUserLimit(1)
            .startAt(LocalDateTime.now().minusDays(1))
            .endAt(LocalDateTime.now().plusDays(10))
            .active(true)
            .build();
    String body = objectMapper.writeValueAsString(req);

    // Anon: /api/vouchers/available -> 200; /api/vouchers/validate -> 401; /api/admin/vouchers ->
    // 401
    mockMvc.perform(get("/api/vouchers/available")).andExpect(status().isOk());
    mockMvc
        .perform(
            post("/api/vouchers/validate").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(get("/api/admin/vouchers")).andExpect(status().isUnauthorized());

    // Customer, Sales, Warehouse bị chặn 403 trên API quản trị voucher
    for (String token : List.of(cust1Token, salesToken, warehouseToken)) {
      mockMvc
          .perform(get("/api/admin/vouchers").header("Authorization", token))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(
              post("/api/admin/vouchers")
                  .header("Authorization", token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(body))
          .andExpect(status().isForbidden());
    }

    // Admin được toàn quyền tạo & xem danh sách
    mockMvc
        .perform(
            post("/api/admin/vouchers")
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.code").value("RBACTEST"));
  }

  @AfterEach
  void tearDown() throws Exception {
    setField(momoService, "restTemplate", origMomoRestTemplate);
    setField(momoService, "partnerCode", origMomoPartnerCode);
    setField(momoService, "accessKey", origMomoAccessKey);
    setField(momoService, "secretKey", origMomoSecretKey);
    cleanDatabase();
  }

  private void cleanDatabase() {
    voucherUsageRepository.deleteAll();
    paymentRepository.deleteAll();
    orderRepository.deleteAll();
    voucherRepository.deleteAll();
    productRepository.deleteAll();
    brandRepository.deleteAll();
    categoryRepository.deleteAll();
    userRepository.deleteAll();
  }

  private static Object getField(Object target, String fieldName) throws Exception {
    Field f = target.getClass().getDeclaredField(fieldName);
    f.setAccessible(true);
    return f.get(target);
  }

  private static void setField(Object target, String fieldName, Object value) throws Exception {
    Field f = target.getClass().getDeclaredField(fieldName);
    f.setAccessible(true);
    f.set(target, value);
  }
}
