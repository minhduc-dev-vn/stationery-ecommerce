package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.*;
import com.bookstore.backend.repository.*;
import com.bookstore.backend.utils.JwtUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper mapper;
  @Autowired private JwtUtils jwtUtils;

  @Autowired private UserRepository userRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private ProductImageRepository productImageRepository;
  @Autowired private CartItemRepository cartItemRepository;
  @Autowired private CartRepository cartRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private OrderDetailRepository orderDetailRepository;
  @Autowired private PaymentRepository paymentRepository;

  @MockBean private com.bookstore.backend.service.MomoService momoService;

  private User user;
  private User adminUser;
  private String customerBearer;
  private String adminBearer;
  private Product pen;
  private Product paperA4;
  private Cart cart;

  private void cleanDatabase() {
    paymentRepository.deleteAll();
    orderDetailRepository.deleteAll();
    orderRepository.deleteAll();
    cartItemRepository.deleteAll();
    cartRepository.deleteAll();
    productImageRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    brandRepository.deleteAll();
    userRepository.deleteAll();
  }

  @BeforeEach
  void setup() {
    cleanDatabase();

    user =
        userRepository.save(
            User.builder()
                .email("khachhang@gocbut.vn")
                .fullname("Khách Hàng Demo")
                .password("pass123")
                .role(3)
                .status(1)
                .build());

    adminUser =
        userRepository.save(
            User.builder()
                .email("admin@gocbut.vn")
                .fullname("Quản Trị Viên")
                .password("pass123")
                .role(0)
                .status(1)
                .build());

    customerBearer = "Bearer " + jwtUtils.generateToken(user);
    adminBearer = "Bearer " + jwtUtils.generateToken(adminUser);

    Brand netMuc =
        brandRepository.save(
            Brand.builder().name("Nét Mực").slug("net-muc").createdAt(LocalDateTime.now()).build());

    Brand nepGiay =
        brandRepository.save(
            Brand.builder()
                .name("Nếp Giấy")
                .slug("nep-giay")
                .createdAt(LocalDateTime.now())
                .build());

    Category catPen =
        categoryRepository.save(
            Category.builder()
                .name("Bút viết")
                .slug("but-viet")
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    Category catPaper =
        categoryRepository.save(
            Category.builder()
                .name("Sổ tay và giấy")
                .slug("so-tay-va-giay")
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    pen =
        productRepository.save(
            Product.builder()
                .name("Bút gel xanh 0,5 mm")
                .slug("but-gel-xanh-0-5-mm")
                .saleUnit("cây")
                .specification("1 bút bấm, mực xanh")
                .description("Bút gel xanh 0,5 mm viết êm")
                .price(10000L)
                .discount(1000L)
                .stock(80)
                .status(1)
                .brand(netMuc)
                .category(catPen)
                .createdAt(LocalDateTime.now())
                .build());

    paperA4 =
        productRepository.save(
            Product.builder()
                .name("Giấy in A4 80 gsm")
                .slug("giay-in-a4-80-gsm")
                .saleUnit("ram")
                .specification("A4, 80 g/m², 500 tờ/ram")
                .description("Giấy in A4 80 gsm định lượng chuẩn")
                .price(80000L)
                .discount(0L)
                .stock(25)
                .status(1)
                .brand(nepGiay)
                .category(catPaper)
                .createdAt(LocalDateTime.now())
                .build());

    cart = cartRepository.save(Cart.builder().user(user).createdAt(LocalDateTime.now()).build());
    cartItemRepository.save(CartItem.builder().cart(cart).product(pen).quantity(2).build());
  }

  @AfterEach
  void tearDown() {
    cleanDatabase();
  }

  // Kịch bản nghiệm thu xuyên suốt 98.000 đồng:
  // 2 cây bút gel xanh (10.000 - 1.000) + 1 ram giấy A4 (80.000) = 98.000 đồng
  // Kho bút 80 -> 78, kho giấy 25 -> 24, snapshot bất biến sau khi đổi giá catalog,
  // giao thành công -> doanh thu tăng 98.000 và số lượng bán tăng 3.
  @Test
  void acceptanceScenario98000_COD_snapshotsImmutable_andRevenueStats() throws Exception {
    Map<String, Object> payload =
        Map.of(
            "fullname", "Nguyễn Minh An",
            "phone", "0912345678",
            "speaddress", "123 Lê Lợi",
            "city", "TP.HCM",
            "ward", "Phường Bến Nghé",
            "paymethod", "cod",
            "items",
                List.of(
                    Map.of("productId", pen.getId(), "quantity", 2),
                    Map.of("productId", paperA4.getId(), "quantity", 1)));

    MvcResult createResult =
        mockMvc
            .perform(
                post("/api/order/user/{userId}", user.getId())
                    .header("Authorization", customerBearer)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(payload)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value(0))
            .andExpect(jsonPath("$.total").value(98000))
            .andExpect(jsonPath("$.items.length()").value(2))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].name")
                    .value("Bút gel xanh 0,5 mm"))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].saleUnit").value("cây"))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].specification")
                    .value("1 bút bấm, mực xanh"))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].price").value(10000))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].discount").value(1000))
            .andExpect(jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].quantity").value(2))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + paperA4.getId() + "')].name")
                    .value("Giấy in A4 80 gsm"))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + paperA4.getId() + "')].saleUnit")
                    .value("ram"))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + paperA4.getId() + "')].specification")
                    .value("A4, 80 g/m², 500 tờ/ram"))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + paperA4.getId() + "')].price").value(80000))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + paperA4.getId() + "')].discount").value(0))
            .andExpect(
                jsonPath("$.items[?(@.productId=='" + paperA4.getId() + "')].quantity").value(1))
            .andReturn();

    JsonNode createdJson = mapper.readTree(createResult.getResponse().getContentAsString());
    String orderId = createdJson.get("id").asText();

    // Kiểm tra tồn kho sau COD và giỏ hàng đã được dọn
    assertThat(productRepository.findById(pen.getId()).orElseThrow().getStock()).isEqualTo(78);
    assertThat(productRepository.findById(paperA4.getId()).orElseThrow().getStock()).isEqualTo(24);
    assertThat(cartRepository.findByUserId(user.getId())).isNotPresent();

    // Thay đổi giá và tên sản phẩm trong catalog sau khi đặt
    Product penInDb = productRepository.findById(pen.getId()).orElseThrow();
    penInDb.setName("Bút gel xanh đổi tên");
    penInDb.setPrice(25000L);
    penInDb.setDiscount(0L);
    productRepository.save(penInDb);

    // Đọc lại đơn cũ bằng JWT của chính khách hàng phải giữ nguyên giá trị và snapshot lúc mua
    mockMvc
        .perform(get("/api/order/{id}", orderId).header("Authorization", customerBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(98000))
        .andExpect(
            jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].name")
                .value("Bút gel xanh 0,5 mm"))
        .andExpect(jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].saleUnit").value("cây"))
        .andExpect(
            jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].specification")
                .value("1 bút bấm, mực xanh"))
        .andExpect(jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].price").value(10000))
        .andExpect(jsonPath("$.items[?(@.productId=='" + pen.getId() + "')].discount").value(1000));

    // Chuyển trạng thái tuần tự 0 -> 1 -> 2 -> 3 (Giao thành công) theo máy trạng thái T09
    for (int nextStatus : new int[] {1, 2, 3}) {
      mockMvc
          .perform(
              put("/api/order/{id}", orderId)
                  .header("Authorization", adminBearer)
                  .param("status", String.valueOf(nextStatus)))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value(nextStatus));
    }

    mockMvc
        .perform(get("/api/order/statistics").header("Authorization", adminBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalRevenue").value(98000))
        .andExpect(jsonPath("$.todayRevenue").value(98000))
        .andExpect(jsonPath("$.totalSoldQuantity").value(3))
        .andExpect(jsonPath("$.todaySoldQuantity").value(3));
  }

  // Kiểm tra rollback toàn bộ transaction khi mặt hàng thứ 2 không đủ tồn kho
  // (số lượng nằm trong giới hạn 1..15 để chắc chắn đi qua kiểm tra giới hạn và kích hoạt rollback)
  @Test
  void createOrder_COD_rollsBackWhenSecondItemInsufficientStock() throws Exception {
    paperA4.setStock(2);
    productRepository.save(paperA4);

    Map<String, Object> payload =
        Map.of(
            "fullname", "Nguyễn Minh An",
            "phone", "0912345678",
            "speaddress", "123 Lê Lợi",
            "city", "TP.HCM",
            "ward", "Phường Bến Nghé",
            "paymethod", "cod",
            "items",
                List.of(
                    Map.of("productId", pen.getId(), "quantity", 2),
                    Map.of("productId", paperA4.getId(), "quantity", 5)));

    mockMvc
        .perform(
            post("/api/order/user/{userId}", user.getId())
                .header("Authorization", customerBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isBadRequest());

    // Tồn kho mặt hàng đầu tiên KHÔNG bị trừ (đã rollback), không có đơn nào được lưu, giỏ hàng còn
    // nguyên
    assertThat(productRepository.findById(pen.getId()).orElseThrow().getStock()).isEqualTo(80);
    assertThat(productRepository.findById(paperA4.getId()).orElseThrow().getStock()).isEqualTo(2);
    assertThat(orderRepository.count()).isZero();
    assertThat(cartRepository.findByUserId(user.getId())).isPresent();
  }

  // Từ chối đặt hàng khi tổng số lượng cùng một productId vượt giới hạn 15 sau khi gộp
  @Test
  void createOrder_COD_rejectsQuantityExceedingMax15AfterMergingDuplicates() throws Exception {
    Map<String, Object> payload =
        Map.of(
            "fullname", "Nguyễn Minh An",
            "phone", "0912345678",
            "speaddress", "123 Lê Lợi",
            "city", "TP.HCM",
            "ward", "Phường Bến Nghé",
            "paymethod", "cod",
            "items",
                List.of(
                    Map.of("productId", pen.getId(), "quantity", 10),
                    Map.of("productId", pen.getId(), "quantity", 6)));

    mockMvc
        .perform(
            post("/api/order/user/{userId}", user.getId())
                .header("Authorization", customerBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isBadRequest());

    assertThat(productRepository.findById(pen.getId()).orElseThrow().getStock()).isEqualTo(80);
    assertThat(orderRepository.count()).isZero();
  }

  // Hủy đơn COD hoàn kho đúng một lần
  @Test
  void cancelCODOrder_restoresStockExactlyOnce() throws Exception {
    Map<String, Object> payload =
        Map.of(
            "fullname", "Customer",
            "phone", "0361234567",
            "speaddress", "Addr",
            "city", "City",
            "ward", "Ward",
            "paymethod", "cod",
            "items", List.of(Map.of("productId", paperA4.getId(), "quantity", 2)));

    MvcResult createResult =
        mockMvc
            .perform(
                post("/api/order/user/{userId}", user.getId())
                    .header("Authorization", customerBearer)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(mapper.writeValueAsString(payload)))
            .andExpect(status().isOk())
            .andReturn();

    String orderId =
        mapper.readTree(createResult.getResponse().getContentAsString()).get("id").asText();
    assertThat(productRepository.findById(paperA4.getId()).orElseThrow().getStock()).isEqualTo(23);

    // Hủy lần 1 -> hoàn 2 ram (23 -> 25)
    mockMvc
        .perform(
            put("/api/order/{id}", orderId)
                .header("Authorization", adminBearer)
                .param("status", "4"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(4));
    assertThat(productRepository.findById(paperA4.getId()).orElseThrow().getStock()).isEqualTo(25);

    // Gửi hủy lần 2 -> không cộng trùng
    mockMvc
        .perform(
            put("/api/order/{id}", orderId)
                .header("Authorization", adminBearer)
                .param("status", "4"))
        .andExpect(status().isOk());
    assertThat(productRepository.findById(paperA4.getId()).orElseThrow().getStock()).isEqualTo(25);
  }

  @Test
  void createOrder_Momo_statusMinusOne_noStockChange() throws Exception {
    Map<String, Object> payload =
        Map.of(
            "fullname", "Customer",
            "phone", "0581234567",
            "speaddress", "Addr",
            "city", "City",
            "ward", "Ward",
            "paymethod", "momo",
            "items", List.of(Map.of("productId", pen.getId(), "quantity", 3)));

    mockMvc
        .perform(
            post("/api/order/user/{userId}", user.getId())
                .header("Authorization", customerBearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(payload)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(-1))
        .andExpect(jsonPath("$.total").value(27000))
        .andExpect(jsonPath("$.items[0].productId").value(pen.getId()));

    assertThat(productRepository.findById(pen.getId()).orElseThrow().getStock()).isEqualTo(80);
  }

  @Test
  void getOrderById_shouldReturnOrder() throws Exception {
    Order order =
        Order.builder()
            .orderCode("GET1")
            .fullname("C")
            .phone("0912345678")
            .speaddress("A")
            .city("C")
            .ward("W")
            .paymethod("cod")
            .status(0)
            .total(9000L)
            .user(user)
            .createdAt(LocalDateTime.now())
            .build();

    OrderDetail detail =
        OrderDetail.builder()
            .product(pen)
            .order(order)
            .productName(pen.getName())
            .saleUnit(pen.getSaleUnit())
            .specification(pen.getSpecification())
            .quantity(1)
            .price(pen.getPrice())
            .discount(pen.getDiscount())
            .build();

    order.setItems(List.of(detail));
    order = orderRepository.save(order);

    mockMvc
        .perform(get("/api/order/{id}", order.getId()).header("Authorization", customerBearer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderCode").value("GET1"))
        .andExpect(jsonPath("$.items[0].productId").value(pen.getId()))
        .andExpect(jsonPath("$.items[0].saleUnit").value("cây"));
  }

  @Test
  void getAllOrders_shouldReturnPaged() throws Exception {
    orderRepository.save(
        Order.builder()
            .orderCode("A1")
            .fullname("A")
            .phone("0901111111")
            .speaddress("a")
            .city("c")
            .ward("w")
            .paymethod("cod")
            .status(0)
            .total(10000L)
            .user(user)
            .createdAt(LocalDateTime.now())
            .build());

    orderRepository.save(
        Order.builder()
            .orderCode("A2")
            .fullname("B")
            .phone("0902222222")
            .speaddress("b")
            .city("c")
            .ward("w")
            .paymethod("cod")
            .status(0)
            .total(20000L)
            .user(user)
            .createdAt(LocalDateTime.now())
            .build());

    mockMvc
        .perform(
            get("/api/order")
                .header("Authorization", adminBearer)
                .param("page", "1")
                .param("limit", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orders").isArray())
        .andExpect(jsonPath("$.total").value(2));

    // Tìm theo họ tên người nhận
    mockMvc
        .perform(
            get("/api/order")
                .header("Authorization", adminBearer)
                .param("q", "B")
                .param("status", "0"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.orders[0].orderCode").value("A2"));

    // Tìm theo số điện thoại người nhận
    mockMvc
        .perform(get("/api/order").header("Authorization", adminBearer).param("q", "090111"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.orders[0].orderCode").value("A1"));

    // Chặn khoảng ngày không hợp lệ (start > end) -> HTTP 400
    mockMvc
        .perform(
            get("/api/order")
                .header("Authorization", adminBearer)
                .param("start", "2027-01-10")
                .param("end", "2027-01-01"))
        .andExpect(status().isBadRequest());
  }
}
