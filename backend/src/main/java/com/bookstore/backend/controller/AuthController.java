package com.bookstore.backend.controller;

import com.bookstore.backend.dto.LoginRequest;
import com.bookstore.backend.dto.LoginResponse;
import com.bookstore.backend.dto.RegisterRequest;
import com.bookstore.backend.dto.UserDTO;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.service.AuthService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/register")
  public ResponseEntity<UserDTO> register(@RequestBody RegisterRequest request) {
    UserDTO created = authService.register(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @PostMapping("/login")
  public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
    LoginResponse response = authService.login(request);
    return ResponseEntity.ok(response);
  }

  @GetMapping("/me")
  public ResponseEntity<UserDTO> getCurrentUser() {
    String userId = SecurityUtils.requireCurrentUserId();
    UserDTO user = authService.getCurrentUser(userId);
    return ResponseEntity.ok(user);
  }

  @PostMapping("/logout")
  public ResponseEntity<Map<String, String>> logout() {
    SecurityUtils.requireCurrentUserId();
    return ResponseEntity.ok(
        Map.of(
            "message",
            "Đăng xuất thành công. Vì hệ thống dùng JWT stateless, frontend cần xóa token đã lưu."));
  }
}
