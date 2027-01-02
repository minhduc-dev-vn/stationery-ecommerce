package com.bookstore.backend.controller;

import com.bookstore.backend.dto.MomoResponse;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.service.MomoService;
import com.bookstore.backend.service.OrderService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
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

  /**
   * IPN server-to-server từ cổng thanh toán MoMo (T10): xác minh chữ ký HMAC-SHA256 trước khi trừ
   * tồn kho, ghi nhận Payment và chuyển trạng thái đơn từ -1 sang 0.
   */
  @PostMapping("/ipn")
  public ResponseEntity<?> handleIpn(@RequestBody(required = false) Map<String, Object> payload)
      throws Exception {
    if (payload == null || !momoService.validateSignature(payload)) {
      throw new IllegalArgumentException("Chữ ký xác thực MoMo IPN không hợp lệ");
    }

    String resultCode =
        payload.get("resultCode") != null ? String.valueOf(payload.get("resultCode")).trim() : "";
    if ("0".equals(resultCode)) {
      momoService.handleSuccessfulPayment(new HashMap<>(payload));
    }

    return ResponseEntity.noContent().build();
  }
}
