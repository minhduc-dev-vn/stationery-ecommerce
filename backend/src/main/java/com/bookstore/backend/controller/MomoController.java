package com.bookstore.backend.controller;

import com.bookstore.backend.dto.MomoResponse;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.service.MomoService;
import com.bookstore.backend.service.OrderService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payment/momo")
@RequiredArgsConstructor
public class MomoController {

  @Value("${frontend.url}")
  private String frontendUrl;

  private final MomoService momoService;
  private final OrderService orderService;

  @PostMapping("/qr/{orderCode}")
  public ResponseEntity<MomoResponse> payWithMomo(@PathVariable String orderCode) throws Exception {
    String currentUserId = SecurityUtils.requireCurrentUserId();
    OrderDTO orderDTO = orderService.getOrderByOrderCodeForMomoPayment(orderCode, currentUserId);
    MomoResponse response = momoService.createPayment(orderDTO);
    return ResponseEntity.ok(response);
  }

  /**
   * Browser redirect từ cổng MoMo chỉ dùng để điều hướng người dùng quay lại frontend. T04 tạm vô
   * hiệu hóa việc tự đánh dấu thanh toán thành công từ query params chưa xác minh chữ ký; luồng xác
   * minh IPN server-to-server sẽ được triển khai hoàn chỉnh tại T10.
   */
  @GetMapping("/redirect")
  public ResponseEntity<Void> handleRedirect(
      @RequestParam(required = false) String resultCode,
      @RequestParam(required = false) String orderId,
      @RequestParam(required = false) String transId,
      @RequestParam(required = false) String message) {
    String redirectUrl;

    if ("0".equals(resultCode) && orderId != null && !orderId.isBlank()) {
      String encodedOrderCode = URLEncoder.encode(orderId.trim(), StandardCharsets.UTF_8);
      redirectUrl = frontendUrl + "/order-result?result=pending&orderCode=" + encodedOrderCode;
    } else {
      redirectUrl = frontendUrl + "/";
    }

    return ResponseEntity.status(302).header("Location", redirectUrl).build();
  }
}
