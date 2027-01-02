package com.bookstore.backend.service;

import com.bookstore.backend.dto.LoginRequest;
import com.bookstore.backend.dto.LoginResponse;
import com.bookstore.backend.dto.RegisterRequest;
import com.bookstore.backend.dto.UserDTO;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.security.UserRole;
import com.bookstore.backend.utils.JwtUtils;
import com.bookstore.backend.utils.ValidationUtils;
import java.util.Map;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtUtils jwtUtils;

  public AuthService(
      UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtils jwtUtils) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtUtils = jwtUtils;
  }

  // Đăng ký tài khoản khách hàng công khai (luôn gán role = CUSTOMER, status = 1)
  public UserDTO register(RegisterRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Thông tin đăng ký không hợp lệ");
    }

    String fullname = request.getFullname() != null ? request.getFullname().trim() : "";
    if (fullname.isEmpty()) {
      throw new IllegalArgumentException("Họ tên không được để trống");
    }
    if (fullname.length() > 50) {
      throw new IllegalArgumentException("Họ tên không được vượt quá 50 ký tự");
    }

    String email = request.getEmail() != null ? request.getEmail().trim() : "";
    if (!ValidationUtils.validateEmail(email) || email.length() > 100) {
      throw new IllegalArgumentException("Email không hợp lệ");
    }

    if (userRepository.findByEmail(email).isPresent()) {
      throw new IllegalArgumentException("Email này đã được sử dụng");
    }

    String password = request.getPassword();
    if (password == null || password.length() < 6) {
      throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự");
    }

    User user =
        User.builder()
            .fullname(fullname)
            .email(email)
            .password(passwordEncoder.encode(password))
            .role(UserRole.CUSTOMER.getCode())
            .status(1)
            .build();

    User saved = userRepository.save(user);

    return UserDTO.builder()
        .id(saved.getId())
        .fullname(saved.getFullname())
        .email(saved.getEmail())
        .role(saved.getRole())
        .status(saved.getStatus())
        .build();
  }

  public static final String LOGIN_FAILED_MESSAGE =
      "Email hoặc mật khẩu không chính xác hoặc tài khoản không khả dụng";

  // Đăng nhập
  public LoginResponse login(LoginRequest request) {
    if (request == null
        || request.getEmail() == null
        || request.getEmail().isBlank()
        || request.getPassword() == null
        || request.getPassword().isEmpty()) {
      throw new IllegalArgumentException(LOGIN_FAILED_MESSAGE);
    }

    User user =
        userRepository
            .findByEmail(request.getEmail().trim())
            .orElseThrow(() -> new IllegalArgumentException(LOGIN_FAILED_MESSAGE));

    if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
      throw new IllegalArgumentException(LOGIN_FAILED_MESSAGE);
    }

    if (!Integer.valueOf(1).equals(user.getStatus())) {
      throw new IllegalArgumentException(LOGIN_FAILED_MESSAGE);
    }

    String token = jwtUtils.generateToken(user);

    return LoginResponse.builder()
        .token(token)
        .id(user.getId())
        .email(user.getEmail())
        .fullname(user.getFullname())
        .role(user.getRole())
        .build();
  }

  // Lấy thông tin tài khoản hiện hành từ database (đảm bảo role/status luôn cập nhật)
  public UserDTO getCurrentUser(String userId) {
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () -> new AuthenticationCredentialsNotFoundException("Tài khoản không tồn tại"));

    if (!Integer.valueOf(1).equals(user.getStatus())) {
      throw new AuthenticationCredentialsNotFoundException("Tài khoản của bạn đã bị khóa");
    }

    return UserDTO.builder()
        .id(user.getId())
        .fullname(user.getFullname())
        .email(user.getEmail())
        .role(user.getRole())
        .status(user.getStatus())
        .build();
  }

  // Đọc claims từ token
  public Map<String, Object> getUserFromToken(String token) {
    return jwtUtils.getUserFromToken(token);
  }
}
