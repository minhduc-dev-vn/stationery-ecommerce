package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.AddressDTO;
import com.bookstore.backend.entities.Address;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.AddressRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.utils.ValidationUtils;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class AddressServiceTest {

  @Mock private AddressRepository addressRepository;

  @Mock private UserRepository userRepository;

  @InjectMocks private AddressService addressService;

  private AddressDTO dto;
  private User user;
  private Address address;

  @BeforeEach
  void setup() {
    dto =
        AddressDTO.builder()
            .id("addr1")
            .fullname("John Doe")
            .phone("0987654321")
            .speaddress("123 ABC")
            .ward("Ward 1")
            .city("Hanoi")
            .userId("user123")
            .build();

    user = User.builder().id("user123").fullname("John Doe").email("john@example.com").build();

    address =
        Address.builder()
            .id("addr1")
            .fullname("John Doe")
            .phone("0987654321")
            .speaddress("123 ABC")
            .ward("Ward 1")
            .city("Hanoi")
            .user(user)
            .build();
  }

  // Lấy danh sách địa chỉ của id người dùng
  @Test
  void testGetAddressesByUserId_Success() {
    when(addressRepository.findByUserId("user123")).thenReturn(List.of(address));

    List<AddressDTO> list = addressService.getAddressesByUserId("user123");

    assertEquals(1, list.size());
    assertEquals("user123", list.get(0).getUserId());
    verify(addressRepository).findByUserId("user123");
  }

  // Lấy địa chỉ bằng id của id người dùng
  @Test
  void testGetAddressByIdAndUserId_Success() {
    when(addressRepository.findById("addr1")).thenReturn(Optional.of(address));

    AddressDTO result = addressService.getAddressByIdAndUserId("addr1", "user123");

    assertNotNull(result);
    assertEquals("addr1", result.getId());
    assertEquals("user123", result.getUserId());
  }

  @Test
  void testGetAddressByIdAndUserId_DifferentOwnerDenied() {
    when(addressRepository.findById("addr1")).thenReturn(Optional.of(address));

    assertThrows(
        AccessDeniedException.class,
        () -> addressService.getAddressByIdAndUserId("addr1", "other-user"));
  }

  @Test
  void testGetAddressByIdAndUserId_NotFound() {
    when(addressRepository.findById("addr1")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> addressService.getAddressByIdAndUserId("addr1", "user123"));
  }

  // Tạo địa chỉ
  @Test
  void testCreateAddress_Success() {
    try (MockedStatic<ValidationUtils> utilities = mockStatic(ValidationUtils.class)) {

      utilities.when(() -> ValidationUtils.validatePhone(dto.getPhone())).thenReturn(true);

      when(userRepository.findById("user123")).thenReturn(Optional.of(user));
      when(addressRepository.save(any(Address.class))).thenReturn(address);

      AddressDTO result = addressService.createAddress("user123", dto);

      assertEquals("addr1", result.getId());
      assertEquals("user123", result.getUserId());
      verify(addressRepository).save(any(Address.class));
    }
  }

  @Test
  void testCreateAddress_DifferentUserIdDenied() {
    AddressDTO foreignDto =
        AddressDTO.builder()
            .fullname("John Doe")
            .phone("0987654321")
            .speaddress("123 ABC")
            .ward("Ward 1")
            .city("Hanoi")
            .userId("other-user")
            .build();

    assertThrows(
        AccessDeniedException.class, () -> addressService.createAddress("user123", foreignDto));
  }

  @Test
  void testCreateAddress_InvalidPhone() {
    try (MockedStatic<ValidationUtils> utilities = mockStatic(ValidationUtils.class)) {

      utilities.when(() -> ValidationUtils.validatePhone(dto.getPhone())).thenReturn(false);

      assertThrows(
          IllegalArgumentException.class, () -> addressService.createAddress("user123", dto));
    }
  }

  @Test
  void testCreateAddress_UserNotFound() {
    try (MockedStatic<ValidationUtils> utilities = mockStatic(ValidationUtils.class)) {

      utilities.when(() -> ValidationUtils.validatePhone(dto.getPhone())).thenReturn(true);

      when(userRepository.findById("user123")).thenReturn(Optional.empty());

      assertThrows(
          EntityNotFoundException.class, () -> addressService.createAddress("user123", dto));
    }
  }

  // Cập nhật địa chỉ
  @Test
  void testUpdateAddress_Success() {
    AddressDTO updateDto =
        AddressDTO.builder()
            .fullname("Updated Name")
            .phone("0999999999")
            .speaddress("New Addr")
            .ward("New Ward")
            .city("New City")
            .userId("user123")
            .build();

    try (MockedStatic<ValidationUtils> utilities = mockStatic(ValidationUtils.class)) {

      utilities.when(() -> ValidationUtils.validatePhone(updateDto.getPhone())).thenReturn(true);

      when(addressRepository.findById("addr1")).thenReturn(Optional.of(address));
      when(addressRepository.save(address)).thenReturn(address);

      AddressDTO result = addressService.updateAddress("addr1", "user123", updateDto);

      assertEquals("Updated Name", result.getFullname());
      assertEquals("New City", result.getCity());
      verify(addressRepository).save(address);
    }
  }

  @Test
  void testUpdateAddress_DifferentOwnerDenied() {
    when(addressRepository.findById("addr1")).thenReturn(Optional.of(address));

    assertThrows(
        AccessDeniedException.class,
        () -> addressService.updateAddress("addr1", "other-user", dto));
  }

  @Test
  void testUpdateAddress_ReassignOwnerDenied() {
    AddressDTO reassignDto =
        AddressDTO.builder()
            .fullname("Updated Name")
            .phone("0999999999")
            .speaddress("New Addr")
            .ward("New Ward")
            .city("New City")
            .userId("victim-user")
            .build();

    when(addressRepository.findById("addr1")).thenReturn(Optional.of(address));

    assertThrows(
        AccessDeniedException.class,
        () -> addressService.updateAddress("addr1", "user123", reassignDto));
  }

  @Test
  void testUpdateAddress_NotFound() {
    when(addressRepository.findById("missing")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class,
        () -> addressService.updateAddress("missing", "user123", dto));
  }

  // Xóa địa chỉ
  @Test
  void testDeleteAddress_Success() {
    when(addressRepository.findById("addr1")).thenReturn(Optional.of(address));

    addressService.deleteAddress("addr1", "user123");

    verify(addressRepository).delete(address);
  }

  @Test
  void testDeleteAddress_DifferentOwnerDenied() {
    when(addressRepository.findById("addr1")).thenReturn(Optional.of(address));

    assertThrows(
        AccessDeniedException.class, () -> addressService.deleteAddress("addr1", "other-user"));
  }

  @Test
  void testDeleteAddress_NotFound() {
    when(addressRepository.findById("missing")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> addressService.deleteAddress("missing", "user123"));
  }
}
