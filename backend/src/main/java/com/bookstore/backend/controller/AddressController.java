package com.bookstore.backend.controller;

import com.bookstore.backend.dto.AddressDTO;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.service.AddressService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/address")
public class AddressController {

  private final AddressService addressService;

  public AddressController(AddressService addressService) {
    this.addressService = addressService;
  }

  @GetMapping("/me")
  public ResponseEntity<List<AddressDTO>> getMyAddresses() {
    String currentUserId = SecurityUtils.requireCurrentUserId();
    return ResponseEntity.ok(addressService.getAddressesByUserId(currentUserId));
  }

  @GetMapping("/{userId}")
  public ResponseEntity<List<AddressDTO>> getAddressesByUserId(@PathVariable String userId) {
    SecurityUtils.requireCurrentUserMatches(userId);
    return ResponseEntity.ok(addressService.getAddressesByUserId(userId));
  }

  @GetMapping("/{userId}/{id}")
  public ResponseEntity<AddressDTO> getAddressByIdAndUserId(
      @PathVariable String userId, @PathVariable String id) {
    SecurityUtils.requireCurrentUserMatches(userId);
    return ResponseEntity.ok(addressService.getAddressByIdAndUserId(id, userId));
  }

  @PostMapping
  public ResponseEntity<AddressDTO> createAddress(@RequestBody AddressDTO dto) {
    String currentUserId = SecurityUtils.requireCurrentUserId();
    return ResponseEntity.ok(addressService.createAddress(currentUserId, dto));
  }

  @PutMapping("/{id}")
  public ResponseEntity<AddressDTO> updateAddress(
      @PathVariable String id, @RequestBody AddressDTO dto) {
    String currentUserId = SecurityUtils.requireCurrentUserId();
    return ResponseEntity.ok(addressService.updateAddress(id, currentUserId, dto));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteAddress(@PathVariable String id) {
    String currentUserId = SecurityUtils.requireCurrentUserId();
    addressService.deleteAddress(id, currentUserId);
    return ResponseEntity.noContent().build();
  }
}
