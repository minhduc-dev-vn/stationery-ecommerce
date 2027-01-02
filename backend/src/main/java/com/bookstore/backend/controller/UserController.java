package com.bookstore.backend.controller;

import com.bookstore.backend.dto.ChangePasswordRequest;
import com.bookstore.backend.dto.UpdateProfileRequest;
import com.bookstore.backend.dto.UserDTO;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.service.UserService;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  // Hồ sơ cá nhân của tài khoản đang đăng nhập
  @GetMapping("/me")
  public ResponseEntity<UserDTO> getMyProfile() {
    String userId = SecurityUtils.requireCurrentUserId();
    return ResponseEntity.ok(userService.getProfile(userId));
  }

  @PutMapping("/me")
  public ResponseEntity<UserDTO> updateMyProfile(@RequestBody UpdateProfileRequest request) {
    String userId = SecurityUtils.requireCurrentUserId();
    return ResponseEntity.ok(userService.updateProfile(userId, request));
  }

  @PatchMapping("/me/password")
  public ResponseEntity<Map<String, String>> changeMyPassword(
      @RequestBody ChangePasswordRequest request) {
    String userId = SecurityUtils.requireCurrentUserId();
    userService.changePassword(userId, request);
    return ResponseEntity.ok(Map.of("message", "Đổi mật khẩu thành công. Vui lòng đăng nhập lại."));
  }

  // Quản trị tài khoản (ADMIN)
  @GetMapping("/customer")
  public ResponseEntity<?> getAllCustomers(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) Integer status) {
    Page<UserDTO> customers = userService.getAllCustomers(page, limit, q, status);
    return ResponseEntity.ok(
        Map.of(
            "customers", customers.getContent(),
            "totalPages", customers.getTotalPages(),
            "total", customers.getTotalElements()));
  }

  @GetMapping("/admin")
  public ResponseEntity<?> getAllAdmins(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) Integer status,
      @RequestParam(required = false) Integer role) {
    Page<UserDTO> admins = userService.getAllAdmins(page, limit, q, status, role);
    return ResponseEntity.ok(
        Map.of(
            "admins", admins.getContent(),
            "totalPages", admins.getTotalPages(),
            "total", admins.getTotalElements()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<UserDTO> getUserById(@PathVariable String id) {
    return userService
        .getUserById(id)
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PostMapping
  public ResponseEntity<UserDTO> createUser(@RequestBody UserDTO dto) {
    UserDTO created = userService.createUser(dto);
    return ResponseEntity.ok(created);
  }

  @PutMapping("/{id}")
  public ResponseEntity<UserDTO> updateUser(@PathVariable String id, @RequestBody UserDTO dto) {
    String actorUserId = SecurityUtils.requireCurrentUserId();
    UserDTO updated = userService.updateUser(id, dto, actorUserId);
    if (updated == null) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(updated);
  }

  @PatchMapping("/status/{id}")
  public ResponseEntity<?> updateUserStatus(
      @PathVariable String id, @RequestBody Map<String, Integer> body) {
    Integer status = body != null ? body.get("status") : null;
    if (status == null) {
      throw new IllegalArgumentException("Tình trạng không để trống");
    }

    String actorUserId = SecurityUtils.requireCurrentUserId();
    User updated = userService.updateUserStatus(id, status, actorUserId);

    return ResponseEntity.ok(
        Map.of(
            "id", updated.getId(),
            "status", updated.getStatus()));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteUser(@PathVariable String id) {
    String actorUserId = SecurityUtils.requireCurrentUserId();
    userService.deleteUser(id, actorUserId);
    return ResponseEntity.noContent().build();
  }
}
