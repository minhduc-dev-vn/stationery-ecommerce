package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.ChangePasswordRequest;
import com.bookstore.backend.dto.UpdateProfileRequest;
import com.bookstore.backend.dto.UserDTO;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.AddressRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class UserServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private AddressRepository addressRepository;
  @Mock private OrderRepository orderRepository;
  @Mock private CartRepository cartRepository;
  @Mock private CartItemRepository cartItemRepository;
  @Mock private PasswordEncoder passwordEncoder;

  @InjectMocks private UserService userService;

  private Pageable pageable;
  private User admin;
  private User salesStaff;
  private User customer;

  @BeforeEach
  void setup() {
    pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());

    admin =
        User.builder()
            .id("admin-1")
            .email("admin@gmail.com")
            .fullname("Admin System")
            .password("$2a$10$hashAdmin")
            .role(0)
            .status(1)
            .build();

    salesStaff =
        User.builder()
            .id("u1")
            .email("sales@gmail.com")
            .fullname("Sales Staff")
            .password("$2a$10$hashSales")
            .role(1)
            .status(1)
            .build();

    customer =
        User.builder()
            .id("u2")
            .email("customer@gmail.com")
            .fullname("Customer")
            .password("$2a$10$hashCustomer")
            .role(3)
            .status(1)
            .build();
  }

  // Lấy các khách hàng
  @Test
  void testGetCustomers_NoFilters() {
    Page<User> page = new PageImpl<>(List.of(customer), pageable, 1);
    when(userRepository.searchByRolesAndFilters(List.of(3), null, null, pageable)).thenReturn(page);

    var result = userService.getAllCustomers(1, 10, null, null);
    assertEquals(1, result.getTotalElements());
    assertEquals("customer@gmail.com", result.getContent().get(0).getEmail());
  }

  @Test
  void testGetCustomers_FilterByQueryAndStatus() {
    Page<User> page = new PageImpl<>(List.of(customer), pageable, 1);
    when(userRepository.searchByRolesAndFilters(List.of(3), 1, "cus", pageable)).thenReturn(page);

    var result = userService.getAllCustomers(1, 10, "  cus  ", 1);
    assertEquals("customer@gmail.com", result.getContent().get(0).getEmail());
  }

  // Lấy quản trị viên và nhân viên (có lọc theo role)
  @Test
  void testGetAdmins_NoFilters() {
    Page<User> page = new PageImpl<>(List.of(admin, salesStaff), pageable, 2);
    when(userRepository.searchByRolesAndFilters(List.of(0, 1, 2), null, null, pageable))
        .thenReturn(page);

    var result = userService.getAllAdmins(1, 10, null, null);
    assertEquals(2, result.getTotalElements());
  }

  @Test
  void testGetAdmins_FilterByRole() {
    Page<User> page = new PageImpl<>(List.of(salesStaff), pageable, 1);
    when(userRepository.searchByRolesAndFilters(List.of(1), 1, "sales", pageable)).thenReturn(page);

    var result = userService.getAllAdmins(1, 10, "sales", 1, 1);
    assertEquals(1, result.getTotalElements());
    assertEquals(1, result.getContent().get(0).getRole());
  }

  @Test
  void testGetAdmins_InvalidRoleCustomer_shouldThrow() {
    assertThrows(
        IllegalArgumentException.class, () -> userService.getAllAdmins(1, 10, null, null, 3));
  }

  // Lấy người dùng theo id (đã bổ sung @Test bị thiếu từ T03.5)
  @Test
  void testGetUserById_Found() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(salesStaff));

    var dto = userService.getUserById("u1");
    assertTrue(dto.isPresent());
    assertEquals("sales@gmail.com", dto.get().getEmail());
    assertNull(dto.get().getPassword());
  }

  @Test
  void testGetUserById_NotFound() {
    when(userRepository.findById("u1")).thenReturn(Optional.empty());

    var dto = userService.getUserById("u1");
    assertTrue(dto.isEmpty());
  }

  // Thêm người dùng
  @Test
  void testCreateUser_Success() {
    when(userRepository.findByEmail("new@gmail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("123456")).thenReturn("ENCODED");

    UserDTO dto =
        UserDTO.builder()
            .email("  NEW@gmail.com ")
            .fullname("  New   User ")
            .password("123456")
            .status(1)
            .role(3)
            .build();

    when(userRepository.save(any()))
        .thenAnswer(
            inv -> {
              User saved = inv.getArgument(0);
              saved.setId("u99");
              return saved;
            });

    UserDTO result = userService.createUser(dto);

    assertNotNull(result.getId());
    assertEquals("New User", result.getFullname());
    assertEquals("new@gmail.com", result.getEmail());
    assertNull(result.getPassword());
  }

  // Cập nhật người dùng
  @Test
  void testUpdateUser_Success() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(salesStaff));
    when(userRepository.findByEmail("new@gmail.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("654321")).thenReturn("ENCODED");
    when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

    UserDTO dto =
        UserDTO.builder()
            .email("new@gmail.com")
            .fullname("New Warehouse")
            .password("654321")
            .role(2)
            .status(0)
            .build();

    UserDTO result = userService.updateUser("u1", dto, "admin-1");

    assertEquals("new@gmail.com", result.getEmail());
    assertEquals(2, result.getRole());
    assertEquals(0, result.getStatus());
    assertNull(result.getPassword());
  }

  @Test
  void testUpdateUser_NotFound() {
    when(userRepository.findById("u1")).thenReturn(Optional.empty());
    var result = userService.updateUser("u1", new UserDTO(), "admin-1");
    assertNull(result);
  }

  @Test
  void testUpdateUser_PreventCustomerToStaffConversion() {
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    UserDTO dto = UserDTO.builder().role(1).build();

    assertThrows(
        IllegalArgumentException.class, () -> userService.updateUser("u2", dto, "admin-1"));
  }

  @Test
  void testUpdateUser_PreventStaffToCustomerConversion() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(salesStaff));
    UserDTO dto = UserDTO.builder().role(3).build();

    assertThrows(
        IllegalArgumentException.class, () -> userService.updateUser("u1", dto, "admin-1"));
  }

  @Test
  void testUpdateUser_PreventSelfPasswordReset() {
    UserDTO dto =
        UserDTO.builder()
            .fullname("Admin System")
            .email("admin@gmail.com")
            .password("newpass999")
            .role(0)
            .status(1)
            .build();

    assertThrows(
        IllegalStateException.class, () -> userService.updateUser("admin-1", dto, "admin-1"));
    assertEquals("$2a$10$hashAdmin", admin.getPassword());
    verify(passwordEncoder, never()).encode(any());
    verify(userRepository, never()).save(any());
  }

  @Test
  void testUpdateUser_SelfProfileWithoutPassword_Success() {
    when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));
    when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

    UserDTO dto =
        UserDTO.builder()
            .fullname("Admin System Updated")
            .email("admin@gmail.com")
            .role(0)
            .status(1)
            .build();

    UserDTO result = userService.updateUser("admin-1", dto, "admin-1");
    assertEquals("Admin System Updated", result.getFullname());
    assertEquals("$2a$10$hashAdmin", admin.getPassword());
    verify(passwordEncoder, never()).encode(any());
  }

  @Test
  void testUpdateUser_PreventSelfDemote() {
    when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));
    UserDTO dto = UserDTO.builder().role(1).build();

    assertThrows(
        IllegalStateException.class, () -> userService.updateUser("admin-1", dto, "admin-1"));
  }

  @Test
  void testUpdateUser_PreventSelfLock() {
    when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));
    UserDTO dto = UserDTO.builder().status(0).build();

    assertThrows(
        IllegalStateException.class, () -> userService.updateUser("admin-1", dto, "admin-1"));
  }

  @Test
  void testUpdateUser_PreventDemotingLastActiveAdmin() {
    when(userRepository.findByRoleAndStatusOrderByIdAscForUpdate(0, 1)).thenReturn(List.of(admin));
    when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));
    UserDTO dto = UserDTO.builder().role(1).build();

    assertThrows(
        IllegalStateException.class, () -> userService.updateUser("admin-1", dto, "other-admin"));
  }

  // Cập nhật status người dùng
  @Test
  void testUpdateUserStatus_Success() {
    when(userRepository.findByRoleAndStatusOrderByIdAscForUpdate(0, 1)).thenReturn(List.of(admin));
    when(userRepository.findById("u1")).thenReturn(Optional.of(salesStaff));
    when(userRepository.save(salesStaff)).thenReturn(salesStaff);

    var result = userService.updateUserStatus("u1", 0, "admin-1");

    assertEquals(0, result.getStatus());
  }

  @Test
  void testUpdateUserStatus_PreventSelfLock() {
    assertThrows(
        IllegalStateException.class, () -> userService.updateUserStatus("admin-1", 0, "admin-1"));
    verify(userRepository, never()).save(any());
  }

  @Test
  void testUpdateUserStatus_PreventLockingLastActiveAdmin() {
    when(userRepository.findByRoleAndStatusOrderByIdAscForUpdate(0, 1)).thenReturn(List.of(admin));
    when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));

    assertThrows(
        IllegalStateException.class,
        () -> userService.updateUserStatus("admin-1", 0, "other-admin"));
  }

  @Test
  void testUpdateUserStatus_NotFound() {
    when(userRepository.findByRoleAndStatusOrderByIdAscForUpdate(0, 1)).thenReturn(List.of(admin));
    when(userRepository.findById("u1")).thenReturn(Optional.empty());
    assertThrows(
        EntityNotFoundException.class, () -> userService.updateUserStatus("u1", 0, "admin-1"));
  }

  // Xóa người dùng
  @Test
  void testDeleteUser_Success() {
    when(userRepository.findByRoleAndStatusOrderByIdAscForUpdate(0, 1)).thenReturn(List.of(admin));
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    when(orderRepository.existsByUser(customer)).thenReturn(false);

    assertDoesNotThrow(() -> userService.deleteUser("u2", "admin-1"));

    verify(cartItemRepository).deleteByCartUserId("u2");
    verify(cartRepository).deleteByUserId("u2");
    verify(addressRepository).deleteByUserId("u2");
    verify(userRepository).deleteById("u2");
  }

  @Test
  void testDeleteUser_PreventSelfDelete() {
    assertThrows(IllegalStateException.class, () -> userService.deleteUser("admin-1", "admin-1"));
    verify(userRepository, never()).deleteById(any());
  }

  @Test
  void testDeleteUser_PreventDeletingLastActiveAdmin() {
    when(userRepository.findByRoleAndStatusOrderByIdAscForUpdate(0, 1)).thenReturn(List.of(admin));
    when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));

    assertThrows(
        IllegalStateException.class, () -> userService.deleteUser("admin-1", "other-admin"));
  }

  @Test
  void testDeleteUser_HasOrders() {
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    when(orderRepository.existsByUser(customer)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> userService.deleteUser("u2", "admin-1"));
  }

  @Test
  void testDeleteUser_NotFound() {
    when(userRepository.findById("u1")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> userService.deleteUser("u1", "admin-1"));
  }

  // Cập nhật thông tin cá nhân không làm thay đổi role, status hay mật khẩu
  @Test
  void testUpdateProfile_PreservesRoleStatusAndPassword() {
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    when(userRepository.findByEmail("customer-new@gmail.com")).thenReturn(Optional.empty());
    when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

    UpdateProfileRequest request =
        new UpdateProfileRequest("  Customer   Updated ", "  Customer-New@gmail.com ");

    UserDTO result = userService.updateProfile("u2", request);

    assertEquals("Customer Updated", result.getFullname());
    assertEquals("customer-new@gmail.com", result.getEmail());
    assertEquals(3, result.getRole());
    assertEquals(1, result.getStatus());
    assertEquals("$2a$10$hashCustomer", customer.getPassword());
    assertNull(result.getPassword());
    verify(passwordEncoder, never()).encode(any());
  }

  @Test
  void testUpdateProfile_DuplicateEmail_shouldThrow() {
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    when(userRepository.findByEmail("admin@gmail.com")).thenReturn(Optional.of(admin));

    UpdateProfileRequest request = new UpdateProfileRequest("Customer", "admin@gmail.com");

    assertThrows(IllegalArgumentException.class, () -> userService.updateProfile("u2", request));
  }

  // Đổi mật khẩu cá nhân
  @Test
  void testChangePassword_Success() {
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    when(passwordEncoder.matches("oldpass", "$2a$10$hashCustomer")).thenReturn(true);
    when(passwordEncoder.matches("newpass123", "$2a$10$hashCustomer")).thenReturn(false);
    when(passwordEncoder.encode("newpass123")).thenReturn("$2a$10$hashNew");

    assertDoesNotThrow(
        () -> userService.changePassword("u2", new ChangePasswordRequest("oldpass", "newpass123")));
    assertEquals("$2a$10$hashNew", customer.getPassword());
    verify(userRepository).save(customer);
  }

  @Test
  void testChangePassword_WrongCurrentPassword_shouldThrow() {
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    when(passwordEncoder.matches("wrongpass", "$2a$10$hashCustomer")).thenReturn(false);

    assertThrows(
        IllegalArgumentException.class,
        () ->
            userService.changePassword("u2", new ChangePasswordRequest("wrongpass", "newpass123")));
    verify(userRepository, never()).save(any());
  }

  @Test
  void testChangePassword_SameAsCurrentPassword_shouldThrow() {
    when(userRepository.findById("u2")).thenReturn(Optional.of(customer));
    when(passwordEncoder.matches("samepass", "$2a$10$hashCustomer")).thenReturn(true);

    assertThrows(
        IllegalArgumentException.class,
        () -> userService.changePassword("u2", new ChangePasswordRequest("samepass", "samepass")));
    verify(userRepository, never()).save(any());
  }

  @Test
  void testChangePassword_TooShortNewPassword_shouldThrow() {
    assertThrows(
        IllegalArgumentException.class,
        () -> userService.changePassword("u2", new ChangePasswordRequest("oldpass", "123")));
  }
}
