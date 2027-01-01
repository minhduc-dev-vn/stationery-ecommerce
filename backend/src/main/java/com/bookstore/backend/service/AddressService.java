package com.bookstore.backend.service;

import com.bookstore.backend.dto.AddressDTO;
import com.bookstore.backend.entities.Address;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.AddressRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.utils.ValidationUtils;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class AddressService {

  private final AddressRepository addressRepository;
  private final UserRepository userRepository;

  public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
    this.addressRepository = addressRepository;
    this.userRepository = userRepository;
  }

  private AddressDTO toDTO(Address address) {
    return AddressDTO.builder()
        .id(address.getId())
        .fullname(address.getFullname())
        .phone(address.getPhone())
        .speaddress(address.getSpeaddress())
        .ward(address.getWard())
        .city(address.getCity())
        .userId(address.getUser() != null ? address.getUser().getId() : null)
        .build();
  }

  public List<AddressDTO> getAddressesByUserId(String userId) {
    return addressRepository.findByUserId(userId).stream().map(this::toDTO).toList();
  }

  public AddressDTO getAddressByIdAndUserId(String id, String userId) {
    Address address =
        addressRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Địa chỉ không tìm thấy"));

    if (address.getUser() == null || !userId.equals(address.getUser().getId())) {
      throw new AccessDeniedException("Bạn không có quyền truy cập địa chỉ này");
    }
    return toDTO(address);
  }

  public AddressDTO createAddress(String currentUserId, AddressDTO dto) {
    if (dto == null || !ValidationUtils.validatePhone(dto.getPhone())) {
      throw new IllegalArgumentException("Số điện thoại không hợp lệ");
    }
    if (dto.getUserId() != null
        && !dto.getUserId().isBlank()
        && !currentUserId.equals(dto.getUserId())) {
      throw new AccessDeniedException("Bạn không thể tạo địa chỉ cho tài khoản khác");
    }

    User user =
        userRepository
            .findById(currentUserId)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    Address address =
        Address.builder()
            .fullname(dto.getFullname())
            .phone(dto.getPhone())
            .speaddress(dto.getSpeaddress())
            .ward(dto.getWard())
            .city(dto.getCity())
            .user(user)
            .build();

    return toDTO(addressRepository.save(address));
  }

  public AddressDTO updateAddress(String id, String currentUserId, AddressDTO dto) {
    if (dto == null || !ValidationUtils.validatePhone(dto.getPhone())) {
      throw new IllegalArgumentException("Số điện thoại không hợp lệ");
    }

    Address existingAddress =
        addressRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Địa chỉ không tìm thấy"));

    if (existingAddress.getUser() == null
        || !currentUserId.equals(existingAddress.getUser().getId())) {
      throw new AccessDeniedException("Bạn không có quyền chỉnh sửa địa chỉ này");
    }

    if (dto.getUserId() != null
        && !dto.getUserId().isBlank()
        && !currentUserId.equals(dto.getUserId())) {
      throw new AccessDeniedException("Không được phép thay đổi chủ sở hữu địa chỉ");
    }

    existingAddress.setFullname(dto.getFullname());
    existingAddress.setPhone(dto.getPhone());
    existingAddress.setSpeaddress(dto.getSpeaddress());
    existingAddress.setWard(dto.getWard());
    existingAddress.setCity(dto.getCity());

    return toDTO(addressRepository.save(existingAddress));
  }

  public void deleteAddress(String id, String currentUserId) {
    Address existingAddress =
        addressRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Địa chỉ không tìm thấy"));

    if (existingAddress.getUser() == null
        || !currentUserId.equals(existingAddress.getUser().getId())) {
      throw new AccessDeniedException("Bạn không có quyền xóa địa chỉ này");
    }

    addressRepository.delete(existingAddress);
  }
}
