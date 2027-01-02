package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.LoginRequest;
import com.bookstore.backend.dto.LoginResponse;
import com.bookstore.backend.dto.RegisterRequest;
import com.bookstore.backend.dto.UserDTO;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.utils.JwtUtils;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class AuthServiceTest {

  @Mock private UserRepository userRepository;

  @Mock private PasswordEncoder passwordEncoder;

  @Mock private JwtUtils jwtUtils;

  @InjectMocks private AuthService authService;

  private User user;
  private LoginRequest request;

  @BeforeEach
  void setup() {
    request = new LoginRequest("test@example.com", "123456");

    user =
        User.builder()
            .id("u1")
            .email("test@example.com")
            .fullname("John Test")
            .password("$2a$10$encrypted")
            .role(3)
            .status(1)
            .build();
  }

  // Đăng nhập thành công
  @Test
  void testLogin_Success() {
    when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("123456", "$2a$10$encrypted")).thenReturn(true);
    when(jwtUtils.generateToken(user)).thenReturn("fake-jwt-token");

    LoginResponse response = authService.login(request);

    assertEquals("fake-jwt-token", response.getToken());
    assertEquals("u1", response.getId());
    verify(jwtUtils).generateToken(user);
  }

  // Email không tồn tại
  @Test
  void testLogin_EmailNotFound() {
    when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());

    IllegalArgumentException ex =
        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    assertEquals(AuthService.LOGIN_FAILED_MESSAGE, ex.getMessage());
    verify(jwtUtils, never()).generateToken(any());
  }

  // Tài khoản đã bị khóa (đúng mật khẩu) — không cấp JWT, trả thông báo chuẩn hóa
  @Test
  void testLogin_UserLocked() {
    user.setStatus(0);
    when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("123456", "$2a$10$encrypted")).thenReturn(true);

    IllegalArgumentException ex =
        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    assertEquals(AuthService.LOGIN_FAILED_MESSAGE, ex.getMessage());
    verify(jwtUtils, never()).generateToken(any());
  }

  // Tài khoản đã bị khóa (sai mật khẩu) — xác minh mật khẩu trước, không lộ trạng thái khóa
  @Test
  void testLogin_UserLockedWrongPassword() {
    user.setStatus(0);
    when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("123456", "$2a$10$encrypted")).thenReturn(false);

    IllegalArgumentException ex =
        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    assertEquals(AuthService.LOGIN_FAILED_MESSAGE, ex.getMessage());
    verify(jwtUtils, never()).generateToken(any());
  }

  // Sai mật khẩu
  @Test
  void testLogin_WrongPassword() {
    when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("123456", "$2a$10$encrypted")).thenReturn(false);

    IllegalArgumentException ex =
        assertThrows(IllegalArgumentException.class, () -> authService.login(request));
    assertEquals(AuthService.LOGIN_FAILED_MESSAGE, ex.getMessage());
    verify(jwtUtils, never()).generateToken(any());
  }

  // Lấy thông tin tài khoản từ token
  @Test
  void testGetUserFromToken() {
    Map<String, Object> mockData = Map.of("id", "u1", "email", "test@example.com");

    when(jwtUtils.getUserFromToken("token123")).thenReturn(mockData);

    Map<String, Object> result = authService.getUserFromToken("token123");

    assertEquals("u1", result.get("id"));
    verify(jwtUtils).getUserFromToken("token123");
  }

  // Đăng ký khách hàng mới thành công (luôn gán role=3, status=1, không trả mật khẩu)
  @Test
  void testRegister_Success() {
    RegisterRequest registerReq =
        new RegisterRequest("Nguyễn Văn Mới", "newcustomer@example.com", "secret123");

    when(userRepository.findByEmail("newcustomer@example.com")).thenReturn(Optional.empty());
    when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashed");
    when(userRepository.save(any(User.class)))
        .thenAnswer(
            inv -> {
              User saved = inv.getArgument(0);
              saved.setId("u-new");
              return saved;
            });

    UserDTO result = authService.register(registerReq);

    assertEquals("u-new", result.getId());
    assertEquals("newcustomer@example.com", result.getEmail());
    assertEquals("Nguyễn Văn Mới", result.getFullname());
    assertEquals(3, result.getRole());
    assertEquals(1, result.getStatus());
    assertNull(result.getPassword());
  }

  @Test
  void testRegister_DuplicateEmail() {
    RegisterRequest registerReq = new RegisterRequest("User", "test@example.com", "secret123");
    when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

    assertThrows(IllegalArgumentException.class, () -> authService.register(registerReq));
  }

  @Test
  void testRegister_InvalidEmailOrShortPassword() {
    assertThrows(
        IllegalArgumentException.class,
        () -> authService.register(new RegisterRequest("User", "not-an-email", "secret123")));
    assertThrows(
        IllegalArgumentException.class,
        () -> authService.register(new RegisterRequest("User", "ok@example.com", "123")));
    assertThrows(
        IllegalArgumentException.class,
        () -> authService.register(new RegisterRequest("   ", "ok@example.com", "secret123")));
  }

  @Test
  void testGetCurrentUser_Success() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));

    UserDTO result = authService.getCurrentUser("u1");

    assertEquals("u1", result.getId());
    assertEquals("test@example.com", result.getEmail());
    assertNull(result.getPassword());
  }

  @Test
  void testGetCurrentUser_LockedThrowsAuthenticationException() {
    user.setStatus(0);
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));

    assertThrows(
        AuthenticationCredentialsNotFoundException.class, () -> authService.getCurrentUser("u1"));
  }
}
