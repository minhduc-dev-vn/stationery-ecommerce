package com.bookstore.backend.service;

import com.bookstore.backend.dto.UpdateProfileRequest;
import com.bookstore.backend.dto.UserDTO;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.AddressRepository;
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

@Service
public class UserService {

  private final UserRepository userRepository;
  private final AddressRepository addressRepository;
  private final OrderRepository orderRepository;
  private final CartRepository cartRepository;
  private final PasswordEncoder passwordEncoder;

  public UserService(
      UserRepository userRepository,
      AddressRepository addressRepository,
      OrderRepository orderRepository,
      CartRepository cartRepository,
      PasswordEncoder passwordEncoder) {
    this.userRepository = userRepository;
    this.addressRepository = addressRepository;
    this.orderRepository = orderRepository;
    this.cartRepository = cartRepository;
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

  // Lấy tất cả khách hàng (role = CUSTOMER)
  public Page<UserDTO> getAllCustomers(int page, int limit, String q, Integer status) {
    Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("createdAt").descending());
    List<Integer> roles = List.of(UserRole.CUSTOMER.getCode());

    Page<User> customersPage;

    if (q != null && !q.isEmpty() && status != null) {
      customersPage =
          userRepository.findByEmailContainingIgnoreCaseAndRoleInAndStatus(
              q, roles, status, pageable);
    } else if (q != null && !q.isEmpty()) {
      customersPage = userRepository.findByEmailContainingIgnoreCaseAndRoleIn(q, roles, pageable);
    } else if (status != null) {
      customersPage = userRepository.findByRoleInAndStatus(roles, status, pageable);
    } else {
      customersPage = userRepository.findByRoleIn(roles, pageable);
    }

    List<UserDTO> dtos = customersPage.getContent().stream().map(this::toDTO).toList();
    return new PageImpl<>(dtos, pageable, customersPage.getTotalElements());
  }

  // Lấy tất cả quản trị viên và nhân viên (role = 0, 1, 2)
  public Page<UserDTO> getAllAdmins(int page, int limit, String q, Integer status) {
    Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("createdAt").descending());
    List<Integer> roles =
        List.of(
            UserRole.ADMIN.getCode(),
            UserRole.SALES_STAFF.getCode(),
            UserRole.WAREHOUSE_STAFF.getCode());

    Page<User> adminsPage;

    if (q != null && !q.isEmpty() && status != null) {
      adminsPage =
          userRepository.findByEmailContainingIgnoreCaseAndRoleInAndStatus(
              q, roles, status, pageable);
    } else if (q != null && !q.isEmpty()) {
      adminsPage = userRepository.findByEmailContainingIgnoreCaseAndRoleIn(q, roles, pageable);
    } else if (status != null) {
      adminsPage = userRepository.findByRoleInAndStatus(roles, status, pageable);
    } else {
      adminsPage = userRepository.findByRoleIn(roles, pageable);
    }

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

  // Cập nhật thông tin cá nhân (tuyệt đối không cho đổi role hoặc status)
  public UserDTO updateProfile(String userId, UpdateProfileRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Thông tin cập nhật không hợp lệ");
    }

    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    if (request.getEmail() != null) {
      String email = request.getEmail().trim();
      if (!ValidationUtils.validateEmail(email) || email.length() > 100) {
        throw new IllegalArgumentException("Email không hợp lệ");
      }
      if (!email.equals(user.getEmail())) {
        if (userRepository.findByEmail(email).isPresent()) {
          throw new IllegalArgumentException("Email này đã được sử dụng");
        }
        user.setEmail(email);
      }
    }

    if (request.getFullname() != null) {
      String fullname = request.getFullname().trim();
      if (fullname.isEmpty()) {
        throw new IllegalArgumentException("Họ tên không được để trống");
      }
      if (fullname.length() > 50) {
        throw new IllegalArgumentException("Họ tên không được vượt quá 50 ký tự");
      }
      user.setFullname(fullname);
    }

    if (request.getPassword() != null && !request.getPassword().isEmpty()) {
      if (request.getPassword().length() < 6) {
        throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự");
      }
      user.setPassword(passwordEncoder.encode(request.getPassword()));
    }

    User saved = userRepository.save(user);
    return toDTO(saved);
  }

  // Tạo user (dành cho ADMIN)
  public UserDTO createUser(UserDTO dto) {
    if (dto == null || !ValidationUtils.validateEmail(dto.getEmail())) {
      throw new IllegalArgumentException("Email không hợp lệ");
    }

    String email = dto.getEmail().trim();
    if (userRepository.findByEmail(email).isPresent()) {
      throw new IllegalArgumentException("Email này đã được sử dụng");
    }

    if (dto.getPassword() == null || dto.getPassword().length() < 6) {
      throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự");
    }

    int roleCode = dto.getRole() != null ? dto.getRole() : UserRole.CUSTOMER.getCode();
    if (!UserRole.isValidCode(roleCode)) {
      throw new IllegalArgumentException("Vai trò người dùng không hợp lệ");
    }

    int status = dto.getStatus() != null ? dto.getStatus() : 1;
    if (status != 0 && status != 1) {
      throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ");
    }

    User user =
        User.builder()
            .email(email)
            .fullname(dto.getFullname())
            .password(passwordEncoder.encode(dto.getPassword()))
            .status(status)
            .role(roleCode)
            .build();

    User saved = userRepository.save(user);
    return toDTO(saved);
  }

  // Cập nhật user (dành cho ADMIN)
  public UserDTO updateUser(String id, UserDTO userDTO) {
    return userRepository
        .findById(id)
        .map(
            user -> {
              if (!ValidationUtils.validateEmail(userDTO.getEmail())) {
                throw new IllegalArgumentException("Email không hợp lệ");
              }

              String email = userDTO.getEmail().trim();
              if (!email.equals(user.getEmail())) {
                if (userRepository.findByEmail(email).isPresent()) {
                  throw new IllegalArgumentException("Email này đã được sử dụng");
                }
                user.setEmail(email);
              }

              if (userDTO.getFullname() != null) {
                user.setFullname(userDTO.getFullname());
              }
              if (userDTO.getPassword() != null && !userDTO.getPassword().isEmpty()) {
                if (userDTO.getPassword().length() < 6) {
                  throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự");
                }
                user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
              }
              if (userDTO.getRole() != null) {
                if (!UserRole.isValidCode(userDTO.getRole())) {
                  throw new IllegalArgumentException("Vai trò người dùng không hợp lệ");
                }
                user.setRole(userDTO.getRole());
              }
              if (userDTO.getStatus() != null) {
                if (userDTO.getStatus() != 0 && userDTO.getStatus() != 1) {
                  throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ");
                }
                user.setStatus(userDTO.getStatus());
              }

              User saved = userRepository.save(user);
              return toDTO(saved);
            })
        .orElse(null);
  }

  // Cập nhật status của user (dành cho ADMIN)
  public User updateUserStatus(String id, Integer status) {
    if (status == null || (status != 0 && status != 1)) {
      throw new IllegalArgumentException("Trạng thái tài khoản không hợp lệ");
    }

    return userRepository
        .findById(id)
        .map(
            user -> {
              user.setStatus(status);
              return userRepository.save(user);
            })
        .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));
  }

  // Xóa user (dành cho ADMIN)
  public void deleteUser(String id) {
    User user =
        userRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    if (orderRepository.existsByUser(user)) {
      throw new IllegalStateException("Người dùng này không thể xóa vì đã mua hàng");
    }

    addressRepository.deleteByUserId(user.getId());
    cartRepository.deleteByUserId(user.getId());
    userRepository.deleteById(id);
  }
}
