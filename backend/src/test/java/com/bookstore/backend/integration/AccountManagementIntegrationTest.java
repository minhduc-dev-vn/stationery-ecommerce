package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.Address;
import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Cart;
import com.bookstore.backend.entities.CartItem;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.AddressRepository;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.security.UserRole;
import com.bookstore.backend.service.UserService;
import com.bookstore.backend.utils.JwtUtils;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountManagementIntegrationTest {

  private static final String RAW_PASS = "GocBut123!";

  @Autowired private MockMvc mockMvc;
  @Autowired private JwtUtils jwtUtils;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private UserService userService;

  @Autowired private UserRepository userRepository;
  @SpyBean private AddressRepository addressRepository;
  @Autowired private CartRepository cartRepository;
  @Autowired private CartItemRepository cartItemRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;

  private User adminUser;
  private User salesUser;
  private User warehouseUser;
  private User customerUser;
  private Product sampleProduct;

  private String bearer(User user) {
    return "Bearer " + jwtUtils.generateToken(user);
  }

  private void cleanDatabase() {
    reset(addressRepository);
    orderRepository.deleteAll();
    cartItemRepository.deleteAll();
    cartRepository.deleteAll();
    addressRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    brandRepository.deleteAll();
    userRepository.deleteAll();
  }

  @BeforeEach
  void setup() {
    cleanDatabase();

    String encoded = passwordEncoder.encode(RAW_PASS);
    adminUser =
        userRepository.save(
            User.builder()
                .email("admin.t052@gocbut.example")
                .fullname("Quản trị viên Góc Bút")
                .password(encoded)
                .role(UserRole.ADMIN.getCode())
                .status(1)
                .createdAt(LocalDateTime.now().minusDays(4))
                .build());

    salesUser =
        userRepository.save(
            User.builder()
                .email("sales.t052@gocbut.example")
                .fullname("Nguyễn Bán Hàng")
                .password(encoded)
                .role(UserRole.SALES_STAFF.getCode())
                .status(1)
                .createdAt(LocalDateTime.now().minusDays(3))
                .build());

    warehouseUser =
        userRepository.save(
            User.builder()
                .email("warehouse.t052@gocbut.example")
                .fullname("Trần Thủ Kho")
                .password(encoded)
                .role(UserRole.WAREHOUSE_STAFF.getCode())
                .status(1)
                .createdAt(LocalDateTime.now().minusDays(2))
                .build());

    customerUser =
        userRepository.save(
            User.builder()
                .email("customer.t052@gocbut.example")
                .fullname("Lê Minh Khách")
                .password(encoded)
                .role(UserRole.CUSTOMER.getCode())
                .status(1)
                .createdAt(LocalDateTime.now().minusDays(1))
                .build());

    Category cat =
        categoryRepository.save(
            Category.builder().name("Bút viết").slug("but-viet-t052").status(1).build());
    Brand brand =
        brandRepository.save(Brand.builder().name("Thiên Long").slug("thien-long-t052").build());
    sampleProduct =
        productRepository.save(
            Product.builder()
                .name("Bút gel xanh 0.5mm")
                .slug("but-gel-xanh-t052")
                .saleUnit("Cây")
                .specification("Ngòi 0.5mm, mực xanh")
                .description("Bút gel mực xanh dùng cho kiểm thử tài khoản")
                .price(10000L)
                .discount(1000L)
                .stock(50)
                .status(1)
                .category(cat)
                .brand(brand)
                .build());
  }

  @AfterEach
  void tearDown() {
    cleanDatabase();
  }

  @Test
  void allFourRoles_canReadUpdateProfileAndChangePassword_andPutMeCannotChangeRoleStatusPassword()
      throws Exception {
    for (User user : List.of(adminUser, salesUser, warehouseUser, customerUser)) {
      String token = bearer(user);
      String oldHash = user.getPassword();

      mockMvc
          .perform(get("/api/user/me").header("Authorization", token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.id").value(user.getId()))
          .andExpect(jsonPath("$.role").value(user.getRole()))
          .andExpect(jsonPath("$.status").value(1))
          .andExpect(jsonPath("$.password").doesNotExist());

      // Thử gửi kèm role/status/password trong PUT /api/user/me -> phải bị bỏ qua
      String newName = "Hồ Sơ Mới " + user.getRole();
      mockMvc
          .perform(
              put("/api/user/me")
                  .header("Authorization", token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      "{\"fullname\":\"  "
                          + newName
                          + "  \",\"email\":\""
                          + user.getEmail()
                          + "\",\"role\":0,\"status\":0,\"password\":\"bypassed123\"}"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.fullname").value(newName))
          .andExpect(jsonPath("$.role").value(user.getRole()))
          .andExpect(jsonPath("$.status").value(1))
          .andExpect(jsonPath("$.password").doesNotExist());

      User refreshed = userRepository.findById(user.getId()).orElseThrow();
      assertThat(refreshed.getRole()).isEqualTo(user.getRole());
      assertThat(refreshed.getStatus()).isEqualTo(1);
      assertThat(refreshed.getPassword()).isEqualTo(oldHash);

      // Đổi mật khẩu qua PATCH /api/user/me/password
      String updatedPass = "NewPass#" + user.getRole() + "99";
      mockMvc
          .perform(
              patch("/api/user/me/password")
                  .header("Authorization", token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      "{\"currentPassword\":\""
                          + RAW_PASS
                          + "\",\"newPassword\":\""
                          + updatedPass
                          + "\"}"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.message").exists());

      // Đăng nhập mật khẩu cũ thất bại (400 theo AuthService), mật khẩu mới thành công
      mockMvc
          .perform(
              post("/api/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      "{\"email\":\"" + user.getEmail() + "\",\"password\":\"" + RAW_PASS + "\"}"))
          .andExpect(status().isBadRequest());

      mockMvc
          .perform(
              post("/api/auth/login")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      "{\"email\":\""
                          + user.getEmail()
                          + "\",\"password\":\""
                          + updatedPass
                          + "\"}"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.token").isNotEmpty());
    }
  }

  @Test
  void changePassword_validationFailures_andUpdateProfileDuplicateEmail() throws Exception {
    String token = bearer(customerUser);

    // Sai mật khẩu hiện tại
    mockMvc
        .perform(
            patch("/api/user/me/password")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"WrongPass!\",\"newPassword\":\"ValidNew123\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Mật khẩu hiện tại không chính xác"));

    // Mật khẩu mới quá ngắn
    mockMvc
        .perform(
            patch("/api/user/me/password")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + RAW_PASS + "\",\"newPassword\":\"123\"}"))
        .andExpect(status().isBadRequest());

    // Mật khẩu mới trùng mật khẩu cũ
    mockMvc
        .perform(
            patch("/api/user/me/password")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"currentPassword\":\""
                        + RAW_PASS
                        + "\",\"newPassword\":\""
                        + RAW_PASS
                        + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Mật khẩu mới không được trùng mật khẩu hiện tại"));

    // Cập nhật email trùng người khác
    mockMvc
        .perform(
            put("/api/user/me")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Lê Minh Khách\",\"email\":\"" + adminUser.getEmail() + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Email này đã được sử dụng"));
  }

  @Test
  void nonAdminRoles_areForbiddenFromManagingUsers() throws Exception {
    for (User nonAdmin : List.of(salesUser, warehouseUser, customerUser)) {
      String token = bearer(nonAdmin);
      mockMvc
          .perform(get("/api/user/customer").header("Authorization", token))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(get("/api/user/admin").header("Authorization", token))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(
              post("/api/user")
                  .header("Authorization", token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      "{\"fullname\":\"Test\",\"email\":\"t@gocbut.example\",\"password\":\"123456\",\"role\":3}"))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(
              patch("/api/user/status/" + customerUser.getId())
                  .header("Authorization", token)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"status\":0}"))
          .andExpect(status().isForbidden());
      mockMvc
          .perform(delete("/api/user/" + customerUser.getId()).header("Authorization", token))
          .andExpect(status().isForbidden());
    }
  }

  @Test
  void admin_searchFilterPaginate_customersAndStaffByFullnameEmailStatusRole() throws Exception {
    String adminToken = bearer(adminUser);
    userRepository.save(
        User.builder()
            .email("blocked.cus@gocbut.example")
            .fullname("Phạm Hoàng Khóa")
            .password(passwordEncoder.encode(RAW_PASS))
            .role(UserRole.CUSTOMER.getCode())
            .status(0)
            .createdAt(LocalDateTime.now())
            .build());

    // Tìm khách hàng theo họ tên
    mockMvc
        .perform(
            get("/api/user/customer").header("Authorization", adminToken).param("q", "Minh Khách"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.customers[0].email").value(customerUser.getEmail()));

    // Lọc khách hàng theo trạng thái bị khóa (0)
    mockMvc
        .perform(get("/api/user/customer").header("Authorization", adminToken).param("status", "0"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.customers[0].email").value("blocked.cus@gocbut.example"));

    // Phân trang khách hàng (limit=1, page=2)
    mockMvc
        .perform(
            get("/api/user/customer")
                .header("Authorization", adminToken)
                .param("page", "2")
                .param("limit", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(2))
        .andExpect(jsonPath("$.totalPages").value(2))
        .andExpect(jsonPath("$.customers.length()").value(1));

    // Lọc nhân viên theo vai trò Nhân viên kho (role=2) và từ khóa họ tên
    mockMvc
        .perform(
            get("/api/user/admin")
                .header("Authorization", adminToken)
                .param("role", "2")
                .param("q", "Thủ Kho"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.admins[0].role").value(2))
        .andExpect(jsonPath("$.admins[0].password").doesNotExist());

    // Truyền role=3 vào danh sách nhân viên bị từ chối 400
    mockMvc
        .perform(get("/api/user/admin").header("Authorization", adminToken).param("role", "3"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void admin_createUpdateLockUnlock_andPreventRoleTypeCrossConversion() throws Exception {
    String adminToken = bearer(adminUser);

    // Chặn đổi khách hàng thành nhân viên
    mockMvc
        .perform(
            put("/api/user/" + customerUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Lê Minh Khách\",\"email\":\""
                        + customerUser.getEmail()
                        + "\",\"role\":1,\"status\":1}"))
        .andExpect(status().isBadRequest());

    // Chặn đổi nhân viên thành khách hàng
    mockMvc
        .perform(
            put("/api/user/" + salesUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Nguyễn Bán Hàng\",\"email\":\""
                        + salesUser.getEmail()
                        + "\",\"role\":3,\"status\":1}"))
        .andExpect(status().isBadRequest());

    // Sửa thông tin khách hàng KHÔNG truyền password -> mật khẩu cũ giữ nguyên
    String oldHash = customerUser.getPassword();
    mockMvc
        .perform(
            put("/api/user/" + customerUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Lê Minh Khách Đã Sửa\",\"email\":\""
                        + customerUser.getEmail()
                        + "\",\"status\":1}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fullname").value("Lê Minh Khách Đã Sửa"))
        .andExpect(jsonPath("$.password").doesNotExist());
    assertThat(userRepository.findById(customerUser.getId()).orElseThrow().getPassword())
        .isEqualTo(oldHash);

    // Khóa khách hàng -> bảo toàn địa chỉ, token đang dùng bị từ chối 401
    addressRepository.save(
        Address.builder()
            .fullname("Lê Minh Khách")
            .phone("0901234567")
            .speaddress("123 Lê Lợi")
            .ward("Bến Thành")
            .city("TP.HCM")
            .user(customerUser)
            .build());
    String customerToken = bearer(customerUser);

    mockMvc
        .perform(
            patch("/api/user/status/" + customerUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":0}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(0));

    assertThat(addressRepository.findByUserId(customerUser.getId())).hasSize(1);
    mockMvc
        .perform(get("/api/user/me").header("Authorization", customerToken))
        .andExpect(status().isUnauthorized());

    // Mở khóa lại -> token hợp lệ hoạt động trở lại
    mockMvc
        .perform(
            patch("/api/user/status/" + customerUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":1}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(1));

    mockMvc
        .perform(get("/api/user/me").header("Authorization", customerToken))
        .andExpect(status().isOk());
  }

  @Test
  void admin_selfProtectionAndLastActiveAdminRules_enforcedAcrossAllEndpoints() throws Exception {
    String adminToken = bearer(adminUser);

    // Không tự khóa qua PATCH /status
    mockMvc
        .perform(
            patch("/api/user/status/" + adminUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":0}"))
        .andExpect(status().isConflict());

    // Không tự khóa qua PUT /{id}
    mockMvc
        .perform(
            put("/api/user/" + adminUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Admin\",\"email\":\""
                        + adminUser.getEmail()
                        + "\",\"role\":0,\"status\":0}"))
        .andExpect(status().isConflict());

    // Không tự hạ quyền qua PUT /{id}
    mockMvc
        .perform(
            put("/api/user/" + adminUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Admin\",\"email\":\""
                        + adminUser.getEmail()
                        + "\",\"role\":1,\"status\":1}"))
        .andExpect(status().isConflict());

    // Không tự xóa qua DELETE /{id}
    mockMvc
        .perform(delete("/api/user/" + adminUser.getId()).header("Authorization", adminToken))
        .andExpect(status().isConflict());

    // Tạo thêm Admin thứ 2 -> Admin 1 có thể đổi vai trò / khóa / xóa Admin 2 khi có >= 2 Admin
    // hoạt
    // động
    User secondAdmin =
        userRepository.save(
            User.builder()
                .email("admin2.t052@gocbut.example")
                .fullname("Quản trị viên 2")
                .password(passwordEncoder.encode(RAW_PASS))
                .role(UserRole.ADMIN.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    mockMvc
        .perform(
            patch("/api/user/status/" + secondAdmin.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":0}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(0));

    // Khi chỉ còn 1 Admin hoạt động (adminUser), gọi service trực tiếp với actor khác cũng bị chặn
    assertThatThrownBy(
            () -> userService.updateUserStatus(adminUser.getId(), 0, secondAdmin.getId()))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> userService.deleteUser(adminUser.getId(), secondAdmin.getId()))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void deleteCustomer_cascadesCartItemsCartAndAddresses_andBlocksWhenHasOrders() throws Exception {
    String adminToken = bearer(adminUser);

    addressRepository.save(
        Address.builder()
            .fullname("Lê Minh Khách")
            .phone("0909876543")
            .speaddress("45 Nguyễn Huệ")
            .ward("Bến Nghé")
            .city("TP.HCM")
            .user(customerUser)
            .build());
    Cart cart = cartRepository.save(Cart.builder().user(customerUser).build());
    cartItemRepository.save(
        CartItem.builder().cart(cart).product(sampleProduct).quantity(2).build());

    mockMvc
        .perform(delete("/api/user/" + customerUser.getId()).header("Authorization", adminToken))
        .andExpect(status().isNoContent());

    assertThat(userRepository.findById(customerUser.getId())).isEmpty();
    assertThat(addressRepository.findByUserId(customerUser.getId())).isEmpty();
    assertThat(cartRepository.findByUserId(customerUser.getId())).isEmpty();
    assertThat(cartItemRepository.count()).isZero();

    // Khách hàng đã có đơn -> 409 Conflict và giữ nguyên dữ liệu
    User buyer =
        userRepository.save(
            User.builder()
                .email("buyer.t052@gocbut.example")
                .fullname("Khách Đã Mua")
                .password(passwordEncoder.encode(RAW_PASS))
                .role(UserRole.CUSTOMER.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());
    orderRepository.save(
        Order.builder()
            .orderCode("ORD-T052-01")
            .fullname("Khách Đã Mua")
            .phone("0901112223")
            .speaddress("10 Hai Bà Trưng")
            .ward("Đa Kao")
            .city("TP.HCM")
            .paymethod("cod")
            .status(0)
            .total(18000L)
            .user(buyer)
            .build());

    mockMvc
        .perform(delete("/api/user/" + buyer.getId()).header("Authorization", adminToken))
        .andExpect(status().isConflict())
        .andExpect(
            jsonPath("$.message").value(org.hamcrest.Matchers.containsString("khóa tài khoản")));
    assertThat(userRepository.findById(buyer.getId())).isPresent();
  }

  @Test
  void deleteCustomer_rollsBackTransactionWhenRelatedDeletionFails() {
    addressRepository.save(
        Address.builder()
            .fullname("Lê Minh Khách")
            .phone("0901234567")
            .speaddress("99 Cách Mạng Tháng 8")
            .ward("Phường 10")
            .city("TP.HCM")
            .user(customerUser)
            .build());
    Cart cart = cartRepository.save(Cart.builder().user(customerUser).build());
    cartItemRepository.save(
        CartItem.builder().cart(cart).product(sampleProduct).quantity(1).build());

    doThrow(new RuntimeException("Simulated failure deleting address"))
        .when(addressRepository)
        .deleteByUserId(customerUser.getId());

    assertThatThrownBy(() -> userService.deleteUser(customerUser.getId(), adminUser.getId()))
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("Simulated failure");

    reset(addressRepository);
    // Toàn bộ dữ liệu đã xóa trước lỗi (cartItem, cart) và user phải được rollback nguyên vẹn
    assertThat(userRepository.findById(customerUser.getId())).isPresent();
    assertThat(cartRepository.findByUserId(customerUser.getId())).isPresent();
    assertThat(cartItemRepository.count()).isEqualTo(1);
    assertThat(addressRepository.findByUserId(customerUser.getId())).hasSize(1);
  }

  @Test
  void admin_cannotResetOwnPasswordViaAdminPut_andCanResetOtherUserPassword() throws Exception {
    String adminToken = bearer(adminUser);
    String oldAdminHash = adminUser.getPassword();

    // 1. Admin tự gửi password qua PUT /api/user/{self} -> bị chặn 409 kèm hướng dẫn trang cá nhân
    mockMvc
        .perform(
            put("/api/user/" + adminUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Quản trị viên Góc Bút\",\"email\":\""
                        + adminUser.getEmail()
                        + "\",\"password\":\"Bypassed123!\",\"role\":0,\"status\":1}"))
        .andExpect(status().isConflict())
        .andExpect(
            jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Thông tin cá nhân")));

    // Mật khẩu cũ của Admin vẫn nguyên vẹn 100%
    User unchangedAdmin = userRepository.findById(adminUser.getId()).orElseThrow();
    assertThat(unchangedAdmin.getPassword()).isEqualTo(oldAdminHash);
    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"email\":\""
                        + adminUser.getEmail()
                        + "\",\"password\":\""
                        + RAW_PASS
                        + "\"}"))
        .andExpect(status().isOk());

    // 2. Admin cập nhật họ tên của chính mình KHÔNG truyền password -> 200 OK, mật khẩu giữ nguyên
    mockMvc
        .perform(
            put("/api/user/" + adminUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Quản trị viên Đã Cập Nhật\",\"email\":\""
                        + adminUser.getEmail()
                        + "\",\"role\":0,\"status\":1}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fullname").value("Quản trị viên Đã Cập Nhật"))
        .andExpect(jsonPath("$.password").doesNotExist());
    assertThat(userRepository.findById(adminUser.getId()).orElseThrow().getPassword())
        .isEqualTo(oldAdminHash);

    // 3. Admin đặt lại mật khẩu cho tài khoản khác (salesUser) -> 200 OK
    mockMvc
        .perform(
            put("/api/user/" + salesUser.getId())
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"fullname\":\"Nguyễn Bán Hàng\",\"email\":\""
                        + salesUser.getEmail()
                        + "\",\"password\":\"ResetStaff99!\",\"role\":1,\"status\":1}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.password").doesNotExist());

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"email\":\"" + salesUser.getEmail() + "\",\"password\":\"ResetStaff99!\"}"))
        .andExpect(status().isOk());

    // 4. Đổi mật khẩu qua PATCH /api/user/me/password vẫn yêu cầu mật khẩu hiện tại & hoạt động
    mockMvc
        .perform(
            patch("/api/user/me/password")
                .header("Authorization", adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"currentPassword\":\""
                        + RAW_PASS
                        + "\",\"newPassword\":\"AdminSelfNew99!\"}"))
        .andExpect(status().isOk());

    mockMvc
        .perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"email\":\""
                        + adminUser.getEmail()
                        + "\",\"password\":\"AdminSelfNew99!\"}"))
        .andExpect(status().isOk());
  }

  @Test
  void concurrentLastActiveAdminProtection_twoAdminsLockingEachOther_keepsOneActiveAdmin()
      throws Exception {
    User adminB =
        userRepository.save(
            User.builder()
                .email("admin.b.concurrent@gocbut.example")
                .fullname("Quản trị viên B")
                .password(passwordEncoder.encode(RAW_PASS))
                .role(UserRole.ADMIN.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Callable<String> tx1 =
          () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
              userService.updateUserStatus(adminB.getId(), 0, adminUser.getId());
              return "SUCCESS";
            } catch (IllegalStateException ex) {
              return "CONFLICT";
            }
          };

      Callable<String> tx2 =
          () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
              userService.updateUserStatus(adminUser.getId(), 0, adminB.getId());
              return "SUCCESS";
            } catch (IllegalStateException ex) {
              return "CONFLICT";
            }
          };

      Future<String> f1 = pool.submit(tx1);
      Future<String> f2 = pool.submit(tx2);
      assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
      start.countDown();

      List<String> results = List.of(f1.get(15, TimeUnit.SECONDS), f2.get(15, TimeUnit.SECONDS));
      assertThat(results).containsExactlyInAnyOrder("SUCCESS", "CONFLICT");
      assertThat(userRepository.countByRoleAndStatus(UserRole.ADMIN.getCode(), 1)).isEqualTo(1L);
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void concurrentLastActiveAdminProtection_demoteAndDelete_keepsOneActiveAdmin() throws Exception {
    User adminB =
        userRepository.save(
            User.builder()
                .email("admin.b.demote@gocbut.example")
                .fullname("Quản trị viên B2")
                .password(passwordEncoder.encode(RAW_PASS))
                .role(UserRole.ADMIN.getCode())
                .status(1)
                .createdAt(LocalDateTime.now())
                .build());

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      Callable<String> txDemote =
          () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
              userService.updateUser(
                  adminB.getId(),
                  com.bookstore.backend.dto.UserDTO.builder()
                      .fullname("Quản trị viên B2")
                      .email(adminB.getEmail())
                      .role(UserRole.SALES_STAFF.getCode())
                      .status(1)
                      .build(),
                  adminUser.getId());
              return "SUCCESS";
            } catch (IllegalStateException ex) {
              return "CONFLICT";
            }
          };

      Callable<String> txDelete =
          () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
              userService.deleteUser(adminUser.getId(), adminB.getId());
              return "SUCCESS";
            } catch (IllegalStateException ex) {
              return "CONFLICT";
            }
          };

      Future<String> f1 = pool.submit(txDemote);
      Future<String> f2 = pool.submit(txDelete);
      assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
      start.countDown();

      List<String> results = List.of(f1.get(15, TimeUnit.SECONDS), f2.get(15, TimeUnit.SECONDS));
      assertThat(results).containsExactlyInAnyOrder("SUCCESS", "CONFLICT");
      assertThat(userRepository.countByRoleAndStatus(UserRole.ADMIN.getCode(), 1)).isEqualTo(1L);
    } finally {
      pool.shutdownNow();
    }
  }
}
