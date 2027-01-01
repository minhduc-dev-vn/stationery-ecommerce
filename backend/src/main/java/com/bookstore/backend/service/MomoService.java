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

  @Value("${momo.partnercode}")
  private String partnerCode;

  @Value("${momo.accesskey}")
  private String accessKey;

  @Value("${momo.secretkey}")
  private String secretKey;

  @Value("${momo.url}")
  private String momoUrl;

  @Value("${momo.redirect-url}")
  private String redirectUrl;

  @Value("${momo.ipn-url}")
  private String ipnUrl;

  @Value("${momo.refund-url}")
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

  public MomoResponse createPayment(OrderDTO orderDTO) throws Exception {
    String requestId = UUID.randomUUID().toString();
    String orderId = orderDTO.getOrderCode();
    String amount = String.valueOf(orderDTO.getTotal());
    String orderInfo = "Payment order " + orderId;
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
            .lang("en")
            .signature(signature)
            .build();

    return restTemplate.postForObject(momoUrl, request, MomoResponse.class);
  }

  @Transactional
  public boolean handleSuccessfulPayment(Map<String, Object> payload) throws Exception {
    String orderId = (String) payload.get("orderId");

    Order order =
        orderRepository
            .findByOrderCode(orderId)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));

    if (order.getStatus() != -1) return true;

    boolean enoughStock = true;

    for (OrderDetail detail : order.getItems()) {
      Product product = detail.getProduct();
      if (detail.getQuantity() > product.getStock()) {
        enoughStock = false;
        break;
      }
    }

    if (enoughStock) {
      for (OrderDetail detail : order.getItems()) {
        Product product = detail.getProduct();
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
    String transId = String.valueOf(payload.get("transId"));
    String amount = String.valueOf(payload.get("amount"));
    String originalOrderId = String.valueOf(payload.get("orderId"));

    String refundOrderId = originalOrderId + "_REFUND_" + System.currentTimeMillis();
    String requestId = UUID.randomUUID().toString();
    String description =
        "Hoàn tiền do một hoặc nhiều sản phẩm trong đơn hàng của bạn không đủ số lượng tồn kho";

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
            "lang", "en",
            "description", description,
            "signature", signature);

    Map<String, Object> response = restTemplate.postForObject(refundUrl, requestBody, Map.class);

    if (response != null && !"0".equals(String.valueOf(response.get("resultCode")))) {
      throw new IllegalStateException("Hoàn tiền Momo thất bại " + response);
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
    String orderId = (String) payload.get("orderId");
    String resultCode = String.valueOf(payload.get("resultCode"));
    String transId = String.valueOf(payload.get("transId"));

    String rawSignature =
        "partnerCode="
            + partnerCode
            + "&accessKey="
            + accessKey
            + "&requestId="
            + payload.get("requestId")
            + "&amount="
            + payload.get("amount")
            + "&orderId="
            + orderId
            + "&orderInfo="
            + payload.get("orderInfo")
            + "&orderType="
            + payload.get("orderType")
            + "&transId="
            + transId
            + "&resultCode="
            + resultCode
            + "&message="
            + payload.get("message")
            + "&responseTime="
            + payload.get("responseTime")
            + "&extraData="
            + payload.get("extraData");

    String checkSignature = HmacSHA256(rawSignature, secretKey);
    String signature = (String) payload.get("signature");

    return checkSignature.equals(signature);
  }
}
