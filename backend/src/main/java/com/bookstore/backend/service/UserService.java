package com.bookstore.backend.service;

import com.bookstore.backend.dto.ChangePasswordRequest;
import com.bookstore.backend.dto.UpdateProfileRequest;
import com.bookstore.backend.dto.UserDTO;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.AddressRepository;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.security.UserRole;
import com.bookstore.backend.utils.ValidationUtils;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

  private static final int MIN_PASSWORD_LENGTH = 6;
  private static final int MAX_FULLNAME_LENGTH = 50;
  private static final int MAX_EMAIL_LENGTH = 100;

  private static final List<Integer> STAFF_ROLES =
      List.of(
          UserRole.ADMIN.getCode(),
          UserRole.SALES_STAFF.getCode(),
          UserRole.WAREHOUSE_STAFF.getCode());

  private final UserRepository userRepository;
  private final AddressRepository addressRepository;
  private final OrderRepository orderRepository;
  private final CartRepository cartRepository;
  private final CartItemRepository cartItemRepository;
  private final PasswordEncoder passwordEncoder;

  public UserService(
      UserRepository userRepository,
      AddressRepository addressRepository,
      OrderRepository orderRepository,
      CartRepository cartRepository,
      CartItemRepository cartItemRepository,
      PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.addressRepository = addressRepository;
    this.orderRepository = orderRepository;
    this.cartRepository = cartRepository;
    this.cartItemRepository = cartItemRepository;
    this.passwordEncoder = passwordEncoder;
  }

  private UserDTO toDTO(User user) {
    return UserDTO.builder()
        .id(user.getId())
        .fullname(user.getFullname())
        .email(user.getEmail())
        .role(user.getRole())
        .status(user.getStatus())
        .build();
  }

  private String normalizeFullname(String rawFullname) {
    if (rawFullname == null) {
      throw new IllegalArgumentException("Họ tên không được để trống");
    }
    String normalized = rawFullname.trim().replaceAll("\\s+", " ");
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException("Họ tên không được để trống");
    }
    if (normalized.length() > MAX_FULLNAME_LENGTH) {
      throw new IllegalArgumentException(
          "Họ tên không được vượt quá " + MAX_FULLNAME_LENGTH + " ký tự");
    }
    return normalized;
  }

  private String normalizeEmail(String rawEmail) {
    if (rawEmail == null) {
      throw new IllegalArgumentException("Email không hợp lệ");
    }
    String normalized = rawEmail.trim().toLowerCase();
    if (!ValidationUtils.validateEmail(normalized) || normalized.length() > MAX_EMAIL_LENGTH) {
      throw new IllegalArgumentException("Email không hợp lệ");
    }
    return normalized;
  }

  private void validatePasswordStrength(String password, String fieldLabel) {
    if (password == null || password.isBlank()) {
      throw new IllegalArgumentException(fieldLabel + " không được để trống");
    }
    if (password.length() < MIN_PASSWORD_LENGTH) {
      throw new IllegalArgumentException(
          fieldLabel + " phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự");
    }
  }

  private void validateStatus(Integer status) {
    if (status == null || (status != 0 && status != 1)) {
      throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ");
    }
  }

  private Pageable buildPageable(int page, int limit) {
    int safePage = Math.max(1, page);
    int safeLimit = Math.max(1, Math.min(limit, 100));
    return PageRequest.of(safePage - 1, safeLimit, Sort.by("createdAt").descending());
  }

  private String normalizeQuery(String q) {
    if (q == null) {
      return null;
    }
    String trimmed = q.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private boolean isActiveAdmin(User user) {
    return Integer.valueOf(UserRole.ADMIN.getCode()).equals(user.getRole())
        && Integer.valueOf(1).equals(user.getStatus());
  }

  // Khóa PESSIMISTIC_WRITE toàn bộ Admin đang hoạt động theo thứ tự id tăng dần cố định
  // để tuần tự hóa các giao dịch đồng thời và tránh deadlock trên MySQL InnoDB.
  private List<User> lockActiveAdmins() {
    return userRepository.findByRoleAndStatusOrderByIdAscForUpdate(UserRole.ADMIN.getCode(), 1);
  }

  private void ensureNotLastActiveAdmin(List<User> lockedActiveAdmins, String actionErrorMessage) {
    if (lockedActiveAdmins == null || lockedActiveAdmins.size() <= 1) {
      throw new IllegalStateException(actionErrorMessage);
    }
  }

  // Lấy tất cả khách hàng (role = CUSTOMER) theo từ khóa (họ tên / email) và trạng thái
  public Page<UserDTO> getAllCustomers(int page, int limit, String q, Integer status) {
    if (status != null) {
      validateStatus(status);
    }
    Pageable pageable = buildPageable(page, limit);
    List<Integer> roles = List.of(UserRole.CUSTOMER.getCode());
    Page<User> customersPage =
        userRepository.searchByRolesAndFilters(roles, status, normalizeQuery(q), pageable);

    List<UserDTO> dtos = customersPage.getContent().stream().map(this::toDTO).toList();
    return new PageImpl<>(dtos, pageable, customersPage.getTotalElements());
  }

  // Overload giữ tương thích ngược (không lọc theo role)
  public Page<UserDTO> getAllAdmins(int page, int limit, String q, Integer status) {
    return getAllAdmins(page, limit, q, status, null);
  }

  // Lấy quản trị viên và nhân viên (role = 0, 1, 2) theo từ khóa, trạng thái và vai trò
  public Page<UserDTO> getAllAdmins(int page, int limit, String q, Integer status, Integer role) {
    if (status != null) {
      validateStatus(status);
    }
    List<Integer> roles;
    if (role != null) {
      if (!STAFF_ROLES.contains(role)) {
        throw new IllegalArgumentException("Vai trò nhân viên không hợp lệ");
      }
      roles = List.of(role);
    } else {
      roles = STAFF_ROLES;
    }

    Pageable pageable = buildPageable(page, limit);
    Page<User> adminsPage =
        userRepository.searchByRolesAndFilters(roles, status, normalizeQuery(q), pageable);

    List<UserDTO> dtos = adminsPage.getContent().stream().map(this::toDTO).toList();
    return new PageImpl<>(dtos, pageable, adminsPage.getTotalElements());
  }

  public Optional<UserDTO> getUserById(String id) {
    return userRepository.findById(id).map(this::toDTO);
  }

  // Lấy thông tin cá nhân của chính tài khoản đăng nhập
  public UserDTO getProfile(String userId) {
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));
    return toDTO(user);
  }

  // Cập nhật thông tin cá nhân (chỉ họ tên & email; không đổi role, status hay password)
  @Transactional
  public UserDTO updateProfile(String userId, UpdateProfileRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Thông tin cập nhật không hợp lệ");
    }

    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    if (request.getFullname() == null && request.getEmail() == null) {
      throw new IllegalArgumentException("Vui lòng nhập thông tin cần cập nhật");
    }

    if (request.getEmail() != null) {
      String email = normalizeEmail(request.getEmail());
      if (!email.equalsIgnoreCase(user.getEmail())) {
        if (userRepository.findByEmail(email).isPresent()) {
          throw new IllegalArgumentException("Email này đã được sử dụng");
        }
        user.setEmail(email);
      }
    }

    if (request.getFullname() != null) {
      user.setFullname(normalizeFullname(request.getFullname()));
    }

    User saved = userRepository.save(user);
    return toDTO(saved);
  }

  // Đổi mật khẩu cá nhân (bắt buộc xác minh mật khẩu hiện tại bằng BCrypt)
  @Transactional
  public void changePassword(String userId, ChangePasswordRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Thông tin đổi mật khẩu không hợp lệ");
    }
    if (request.getCurrentPassword() == null || request.getCurrentPassword().isEmpty()) {
      throw new IllegalArgumentException("Vui lòng nhập mật khẩu hiện tại");
    }
    validatePasswordStrength(request.getNewPassword(), "Mật khẩu mới");

    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
      throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
    }

    if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
      throw new IllegalArgumentException("Mật khẩu mới không được trùng mật khẩu hiện tại");
    }

    user.setPassword(passwordEncoder.encode(request.getNewPassword()));
    userRepository.save(user);
  }

  // Tạo tài khoản mới (dành cho ADMIN)
  @Transactional
  public UserDTO createUser(UserDTO dto) {
    if (dto == null) {
      throw new IllegalArgumentException("Thông tin tài khoản không hợp lệ");
    }

    String fullname = normalizeFullname(dto.getFullname());
    String email = normalizeEmail(dto.getEmail());
    if (userRepository.findByEmail(email).isPresent()) {
      throw new IllegalArgumentException("Email này đã được sử dụng");
    }

    validatePasswordStrength(dto.getPassword(), "Mật khẩu");

    int roleCode = dto.getRole() != null ? dto.getRole() : UserRole.CUSTOMER.getCode();
    if (!UserRole.isValidCode(roleCode)) {
      throw new IllegalArgumentException("Vai trò người dùng không hợp lệ");
    }

    int status = dto.getStatus() != null ? dto.getStatus() : 1;
    validateStatus(status);

    User user =
        User.builder()
            .email(email)
            .fullname(fullname)
            .password(passwordEncoder.encode(dto.getPassword()))
            .status(status)
            .role(roleCode)
            .build();

    User saved = userRepository.save(user);
    return toDTO(saved);
  }

  // Overload giữ tương thích
  @Transactional
  public UserDTO updateUser(String id, UserDTO userDTO) {
    return updateUser(id, userDTO, null);
  }

  // Cập nhật tài khoản (dành cho ADMIN, áp dụng đầy đủ quy tắc bảo vệ quyền & trạng thái)
  @Transactional
  public UserDTO updateUser(String id, UserDTO userDTO, String actorUserId) {
    if (userDTO == null) {
      throw new IllegalArgumentException("Thông tin cập nhật không hợp lệ");
    }

    boolean isSelf = actorUserId != null && actorUserId.equals(id);
    if (isSelf && userDTO.getPassword() != null && !userDTO.getPassword().isEmpty()) {
      throw new IllegalStateException(
          "Không thể tự đặt lại mật khẩu qua trang quản trị. Vui lòng sử dụng chức năng Đổi mật khẩu trong trang Thông tin cá nhân.");
    }

    boolean mayReduceActiveAdmin =
        (userDTO.getRole() != null && userDTO.getRole() != UserRole.ADMIN.getCode())
            || Integer.valueOf(0).equals(userDTO.getStatus());
    List<User> lockedActiveAdmins = mayReduceActiveAdmin ? lockActiveAdmins() : null;

    return userRepository
        .findById(id)
        .map(
            user -> {
              if (userDTO.getEmail() != null) {
                String email = normalizeEmail(userDTO.getEmail());
                if (!email.equalsIgnoreCase(user.getEmail())) {
                  if (userRepository.findByEmail(email).isPresent()) {
                    throw new IllegalArgumentException("Email này đã được sử dụng");
                  }
                  user.setEmail(email);
                }
              }

              if (userDTO.getFullname() != null) {
                user.setFullname(normalizeFullname(userDTO.getFullname()));
              }

              if (userDTO.getPassword() != null && !userDTO.getPassword().isEmpty()) {
                validatePasswordStrength(userDTO.getPassword(), "Mật khẩu mới");
                user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
              }

              Integer targetRole = user.getRole();
              if (userDTO.getRole() != null) {
                int requestedRole = userDTO.getRole();
                if (!UserRole.isValidCode(requestedRole)) {
                  throw new IllegalArgumentException("Vai trò người dùng không hợp lệ");
                }

                boolean currentlyCustomer =
                    Integer.valueOf(UserRole.CUSTOMER.getCode()).equals(user.getRole());
                boolean targetIsCustomer = requestedRole == UserRole.CUSTOMER.getCode();
                if (currentlyCustomer != targetIsCustomer) {
                  throw new IllegalArgumentException(
                      "Không thể chuyển đổi giữa tài khoản khách hàng và tài khoản nhân viên");
                }

                if (isSelf
                    && Integer.valueOf(UserRole.ADMIN.getCode()).equals(user.getRole())
                    && requestedRole != UserRole.ADMIN.getCode()) {
                  throw new IllegalStateException(
                      "Bạn không thể tự hạ quyền tài khoản quản trị viên của chính mình");
                }

                targetRole = requestedRole;
              }

              Integer targetStatus = user.getStatus();
              if (userDTO.getStatus() != null) {
                validateStatus(userDTO.getStatus());
                if (isSelf && userDTO.getStatus() == 0) {
                  throw new IllegalStateException("Bạn không thể tự khóa tài khoản của chính mình");
                }
                targetStatus = userDTO.getStatus();
              }

              // Bảo toàn quản trị viên hoạt động cuối cùng của hệ thống (dưới khóa
              // PESSIMISTIC_WRITE)
              boolean willRemainActiveAdmin =
                  Integer.valueOf(UserRole.ADMIN.getCode()).equals(targetRole)
                      && Integer.valueOf(1).equals(targetStatus);
              if (isActiveAdmin(user) && !willRemainActiveAdmin) {
                ensureNotLastActiveAdmin(
                    lockedActiveAdmins,
                    "Không thể khóa hoặc hạ quyền quản trị viên hoạt động cuối cùng của hệ thống");
              }

              user.setRole(targetRole);
              user.setStatus(targetStatus);

              User saved = userRepository.save(user);
              return toDTO(saved);
            })
        .orElse(null);
  }

  // Overload giữ tương thích
  @Transactional
  public User updateUserStatus(String id, Integer status) {
    return updateUserStatus(id, status, null);
  }

  // Khóa / mở khóa tài khoản (dành cho ADMIN)
  @Transactional
  public User updateUserStatus(String id, Integer status, String actorUserId) {
    validateStatus(status);

    if (actorUserId != null && actorUserId.equals(id) && status == 0) {
      throw new IllegalStateException("Bạn không thể tự khóa tài khoản của chính mình");
    }

    List<User> lockedActiveAdmins = status == 0 ? lockActiveAdmins() : null;

    User user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    if (isActiveAdmin(user) && status == 0) {
      ensureNotLastActiveAdmin(
          lockedActiveAdmins, "Không thể khóa quản trị viên hoạt động cuối cùng của hệ thống");
    }

    user.setStatus(status);
    return userRepository.save(user);
  }

  // Overload giữ tương thích
  @Transactional
  public void deleteUser(String id) {
    deleteUser(id, null);
  }

  // Xóa tài khoản đủ điều kiện trong cùng một transaction
  @Transactional
  public void deleteUser(String id, String actorUserId) {
    if (actorUserId != null && actorUserId.equals(id)) {
      throw new IllegalStateException("Bạn không thể tự xóa tài khoản của chính mình");
    }

    List<User> lockedActiveAdmins = lockActiveAdmins();

    User user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    if (isActiveAdmin(user)) {
      ensureNotLastActiveAdmin(
          lockedActiveAdmins, "Không thể xóa quản trị viên hoạt động cuối cùng của hệ thống");
    }

    if (orderRepository.existsByUser(user)) {
      throw new IllegalStateException(
          "Không thể xóa tài khoản đã có đơn hàng. Vui lòng sử dụng chức năng khóa tài khoản.");
    }

    cartItemRepository.deleteByCartUserId(user.getId());
    cartRepository.deleteByUserId(user.getId());
    addressRepository.deleteByUserId(user.getId());
    userRepository.deleteById(id);
  }
}
