package com.bookstore.backend.controller;

import com.bookstore.backend.dto.VoucherDTO;
import com.bookstore.backend.dto.VoucherRequest;
import com.bookstore.backend.dto.VoucherStatusRequest;
import com.bookstore.backend.dto.VoucherUsageDTO;
import com.bookstore.backend.service.VoucherService;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/vouchers")
public class AdminVoucherController {

  private final VoucherService voucherService;

  public AdminVoucherController(VoucherService voucherService) {
    this.voucherService = voucherService;
  }

  @GetMapping
  public ResponseEntity<Map<String, Object>> getAllVouchers(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String discountType) {
    Page<VoucherDTO> voucherPage =
        voucherService.getAdminVouchers(page, limit, q, status, discountType);
    return ResponseEntity.ok(
        Map.of(
            "vouchers", voucherPage.getContent(),
            "totalPages", voucherPage.getTotalPages(),
            "total", voucherPage.getTotalElements()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<VoucherDTO> getVoucherById(@PathVariable String id) {
    return ResponseEntity.ok(voucherService.getAdminVoucherById(id));
  }

  @PostMapping
  public ResponseEntity<VoucherDTO> createVoucher(@RequestBody VoucherRequest request) {
    VoucherDTO created = voucherService.createVoucher(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @PutMapping("/{id}")
  public ResponseEntity<VoucherDTO> updateVoucher(
      @PathVariable String id, @RequestBody VoucherRequest request) {
    return ResponseEntity.ok(voucherService.updateVoucher(id, request));
  }

  @PatchMapping("/{id}/status")
  public ResponseEntity<VoucherDTO> updateVoucherStatus(
      @PathVariable String id, @RequestBody VoucherStatusRequest request) {
    Boolean active = request != null ? request.getActive() : null;
    return ResponseEntity.ok(voucherService.updateVoucherStatus(id, active));
  }

  @GetMapping("/{id}/usages")
  public ResponseEntity<Map<String, Object>> getVoucherUsages(
      @PathVariable String id,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "10") int limit) {
    Page<VoucherUsageDTO> usagePage = voucherService.getVoucherUsages(id, page, limit);
    return ResponseEntity.ok(
        Map.of(
            "usages", usagePage.getContent(),
            "totalPages", usagePage.getTotalPages(),
            "total", usagePage.getTotalElements()));
  }
}
