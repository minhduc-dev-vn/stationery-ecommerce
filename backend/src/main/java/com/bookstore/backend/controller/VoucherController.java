package com.bookstore.backend.controller;

import com.bookstore.backend.dto.VoucherDTO;
import com.bookstore.backend.dto.VoucherValidateRequest;
import com.bookstore.backend.dto.VoucherValidateResponse;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.service.VoucherService;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vouchers")
public class VoucherController {

  private final VoucherService voucherService;

  public VoucherController(VoucherService voucherService) {
    this.voucherService = voucherService;
  }

  @GetMapping("/available")
  public ResponseEntity<Map<String, Object>> getAvailableVouchers() {
    String optionalUserId = SecurityUtils.getCurrentUserIdOrNull();
    List<VoucherDTO> vouchers = voucherService.getAvailableVouchers(optionalUserId);
    return ResponseEntity.ok(Map.of("vouchers", vouchers));
  }

  @PostMapping("/validate")
  public ResponseEntity<VoucherValidateResponse> validateVoucher(
      @RequestBody VoucherValidateRequest request) {
    String userId = SecurityUtils.requireCurrentUserId();
    VoucherValidateResponse result = voucherService.validateVoucherForCheckout(request, userId);
    return ResponseEntity.ok(result);
  }
}
