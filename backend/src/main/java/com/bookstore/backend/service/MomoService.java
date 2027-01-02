package com.bookstore.backend.service;

import com.bookstore.backend.dto.MomoRequest;
import com.bookstore.backend.dto.MomoResponse;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.entities.Cart;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Payment;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Hex;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

@Service
public class MomoService {

  @Value("${momo.partnercode:}")
  private String partnerCode;

  @Value("${momo.accesskey:}")
  private String accessKey;

  @Value("${momo.secretkey:}")
  private String secretKey;

  @Value("${momo.url:https://test-payment.momo.vn/v2/gateway/api/create}")
  private String momoUrl;

  @Value("${momo.redirect-url:http://localhost:8081/api/payment/momo/redirect}")
  private String redirectUrl;

  @Value("${momo.ipn-url:http://localhost:8081/api/payment/momo/ipn}")
  private String ipnUrl;

  @Value("${momo.refund-url:https://test-payment.momo.vn/v2/gateway/api/refund}")
  private String refundUrl;

  private final OrderRepository orderRepository;
  private final CartRepository cartRepository;
  private final ProductRepository productRepository;
  private final PaymentRepository paymentRepository;
  private final RestTemplate restTemplate = new RestTemplate();

  public MomoService(
      OrderRepository orderRepository,
      CartRepository cartRepository,
      ProductRepository productRepository,
      PaymentRepository paymentRepository) {
    this.orderRepository = orderRepository;
    this.cartRepository = cartRepository;
    this.productRepository = productRepository;
    this.paymentRepository = paymentRepository;
  }

  private void requireMomoConfigured() {
    if (partnerCode == null
        || partnerCode.isBlank()
        || accessKey == null
        || accessKey.isBlank()
        || secretKey == null
        || secretKey.isBlank()) {
      throw new IllegalStateException(
          "Cổng thanh toán MoMo sandbox chưa được cấu hình thông tin kết nối (MOMO_PARTNERCODE/ACCESSKEY/SECRETKEY)");
    }
  }

  public MomoResponse createPayment(OrderDTO orderDTO) throws Exception {
    requireMomoConfigured();
    if (orderDTO == null || orderDTO.getTotal() == null || orderDTO.getTotal() < 1000L) {
      throw new IllegalArgumentException(
          "Số tiền thanh toán MoMo không hợp lệ (tối thiểu 1.000 VNĐ)");
    }

    String requestId = UUID.randomUUID().toString();
    String orderId = orderDTO.getOrderCode();
    String amount = String.valueOf(orderDTO.getTotal());
    String orderInfo = "Thanh toan don hang Goc But " + orderId;
    String extraData = "";

    String rawSignature =
        "accessKey="
            + accessKey
            + "&amount="
            + amount
            + "&extraData="
            + extraData
            + "&ipnUrl="
            + ipnUrl
            + "&orderId="
            + orderId
            + "&orderInfo="
            + orderInfo
            + "&partnerCode="
            + partnerCode
            + "&redirectUrl="
            + redirectUrl
            + "&requestId="
            + requestId
            + "&requestType=captureWallet";

    String signature = HmacSHA256(rawSignature, secretKey);

    MomoRequest request =
        MomoRequest.builder()
            .partnerCode(partnerCode)
            .accessKey(accessKey)
            .requestId(requestId)
            .amount(amount)
            .orderId(orderId)
            .orderInfo(orderInfo)
            .redirectUrl(redirectUrl)
            .ipnUrl(ipnUrl)
            .extraData(extraData)
            .requestType("captureWallet")
            .lang("vi")
            .signature(signature)
            .build();

    return restTemplate.postForObject(momoUrl, request, MomoResponse.class);
  }

  @Transactional
  public boolean handleSuccessfulPayment(Map<String, Object> payload) throws Exception {
    String orderId = payload != null ? String.valueOf(payload.get("orderId")) : null;
    if (orderId == null || orderId.isBlank() || "null".equals(orderId)) {
      throw new IllegalArgumentException("Mã đơn hàng MoMo không hợp lệ");
    }

    Order order =
        orderRepository
            .findByOrderCode(orderId)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));

    // Idempotent: nếu đơn đã được xử lý trước đó thì không trừ kho hay tạo payment trùng lặp
    if (!Integer.valueOf(-1).equals(order.getStatus())) {
      return true;
    }

    // Đối chiếu số tiền MoMo báo về với tổng tiền đã chốt của đơn hàng
    if (payload.get("amount") != null) {
      long reportedAmount = Long.parseLong(String.valueOf(payload.get("amount")));
      if (!Long.valueOf(reportedAmount).equals(order.getTotal())) {
        throw new IllegalArgumentException(
            "Số tiền thanh toán MoMo không khớp với giá trị đơn hàng");
      }
    }

    // Khóa sản phẩm theo thứ tự ID cố định để tránh race condition trừ tồn kho âm
    List<OrderDetail> sortedItems = new ArrayList<>(order.getItems());
    sortedItems.sort(
        Comparator.comparing(d -> d.getProduct() != null ? d.getProduct().getId() : ""));

    List<Product> lockedProducts = new ArrayList<>(sortedItems.size());
    boolean enoughStock = true;

    for (OrderDetail detail : sortedItems) {
      Product product =
          productRepository
              .findByIdForUpdate(detail.getProduct().getId())
              .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));
      lockedProducts.add(product);
      if (!Integer.valueOf(1).equals(product.getStatus())
          || product.getStock() == null
          || detail.getQuantity() > product.getStock()) {
        enoughStock = false;
      }
    }

    if (enoughStock) {
      for (int i = 0; i < sortedItems.size(); i++) {
        OrderDetail detail = sortedItems.get(i);
        Product product = lockedProducts.get(i);
        product.setStock(product.getStock() - detail.getQuantity());
        productRepository.save(product);
      }
      order.setStatus(0);
      orderRepository.save(order);

      paymentRepository.save(
          Payment.builder()
              .order(order)
              .paymethod("momo")
              .amount(order.getTotal())
              .transactionId(String.valueOf(payload.get("transId")))
              .status(1)
              .build());

      Cart cart = cartRepository.findByUserId(order.getUser().getId()).orElse(null);
      if (cart != null) {
        cartRepository.delete(cart);
      }

      return true;
    } else {
      payload.put("amount", order.getTotal());
      refundPayment(payload);
      orderRepository.delete(order);
      return false;
    }
  }

  public void refundPayment(Map<String, Object> payload) throws Exception {
    requireMomoConfigured();
    String transId = String.valueOf(payload.get("transId"));
    String amount = String.valueOf(payload.get("amount"));
    String originalOrderId = String.valueOf(payload.get("orderId"));

    String refundOrderId = originalOrderId + "_REFUND_" + System.currentTimeMillis();
    String requestId = UUID.randomUUID().toString();
    String description =
        "Hoàn tiền do một hoặc nhiều sản phẩm trong đơn hàng Góc Bút không đủ tồn kho hoặc đã hủy";

    String rawSignature =
        "accessKey="
            + accessKey
            + "&amount="
            + amount
            + "&description="
            + description
            + "&orderId="
            + refundOrderId
            + "&partnerCode="
            + partnerCode
            + "&requestId="
            + requestId
            + "&transId="
            + transId;

    String signature = HmacSHA256(rawSignature, secretKey);

    Map<String, Object> requestBody =
        Map.of(
            "partnerCode", partnerCode,
            "accessKey", accessKey,
            "requestId", requestId,
            "amount", amount,
            "orderId", refundOrderId,
            "transId", transId,
            "lang", "vi",
            "description", description,
            "signature", signature);

    @SuppressWarnings("unchecked")
    Map<String, Object> response = restTemplate.postForObject(refundUrl, requestBody, Map.class);

    if (response != null && !"0".equals(String.valueOf(response.get("resultCode")))) {
      throw new IllegalStateException("Hoàn tiền MoMo thất bại: " + response);
    }
  }

  private String HmacSHA256(String data, String key) throws Exception {
    Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
    SecretKeySpec secret_key =
        new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    sha256_HMAC.init(secret_key);
    byte[] hash = sha256_HMAC.doFinal(data.getBytes(StandardCharsets.UTF_8));
    return Hex.encodeHexString(hash);
  }

  public boolean validateSignature(Map<String, Object> payload) throws Exception {
    if (payload == null
        || secretKey == null
        || secretKey.isBlank()
        || accessKey == null
        || accessKey.isBlank()
        || partnerCode == null
        || partnerCode.isBlank()) {
      return false;
    }

    String signature =
        payload.get("signature") != null ? String.valueOf(payload.get("signature")) : null;
    if (signature == null || signature.isBlank()) {
      return false;
    }

    String orderId = payload.get("orderId") != null ? String.valueOf(payload.get("orderId")) : "";
    String resultCode =
        payload.get("resultCode") != null ? String.valueOf(payload.get("resultCode")) : "";
    String transId = payload.get("transId") != null ? String.valueOf(payload.get("transId")) : "";
    String amount = payload.get("amount") != null ? String.valueOf(payload.get("amount")) : "";
    String extraData =
        payload.get("extraData") != null ? String.valueOf(payload.get("extraData")) : "";
    String message = payload.get("message") != null ? String.valueOf(payload.get("message")) : "";
    String orderInfo =
        payload.get("orderInfo") != null ? String.valueOf(payload.get("orderInfo")) : "";
    String orderType =
        payload.get("orderType") != null ? String.valueOf(payload.get("orderType")) : "";
    String payType = payload.get("payType") != null ? String.valueOf(payload.get("payType")) : "";
    String requestId =
        payload.get("requestId") != null ? String.valueOf(payload.get("requestId")) : "";
    String responseTime =
        payload.get("responseTime") != null ? String.valueOf(payload.get("responseTime")) : "";

    // Chuẩn chữ ký IPN v2 chính thức của MoMo (sắp xếp theo thứ tự bảng chữ cái)
    String rawSignature =
        "accessKey="
            + accessKey
            + "&amount="
            + amount
            + "&extraData="
            + extraData
            + "&message="
            + message
            + "&orderId="
            + orderId
            + "&orderInfo="
            + orderInfo
            + "&orderType="
            + orderType
            + "&partnerCode="
            + partnerCode
            + "&payType="
            + payType
            + "&requestId="
            + requestId
            + "&responseTime="
            + responseTime
            + "&resultCode="
            + resultCode
            + "&transId="
            + transId;

    String checkSignature = HmacSHA256(rawSignature, secretKey);
    return MessageDigest.isEqual(
        checkSignature.getBytes(StandardCharsets.UTF_8),
        signature.getBytes(StandardCharsets.UTF_8));
  }
}
