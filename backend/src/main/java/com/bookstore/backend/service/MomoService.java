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
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Hex;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class MomoService {

  private static final int CONNECT_TIMEOUT_MS = 5000;
  private static final int READ_TIMEOUT_MS = 10000;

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
  private final Set<String> inFlightRefundOrderCodes = ConcurrentHashMap.newKeySet();
  private RestTemplate restTemplate;

  @Autowired(required = false)
  private TransactionTemplate transactionTemplate;

  public MomoService(
      OrderRepository orderRepository,
      CartRepository cartRepository,
      ProductRepository productRepository,
      PaymentRepository paymentRepository) {
    this.orderRepository = orderRepository;
    this.cartRepository = cartRepository;
    this.productRepository = productRepository;
    this.paymentRepository = paymentRepository;
    this.restTemplate = createDefaultRestTemplate();
  }

  private static RestTemplate createDefaultRestTemplate() {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(CONNECT_TIMEOUT_MS);
    factory.setReadTimeout(READ_TIMEOUT_MS);
    return new RestTemplate(factory);
  }

  void setRestTemplate(RestTemplate restTemplate) {
    this.restTemplate = restTemplate;
  }

  public void acquireRefundGuard(String orderCode) {
    if (orderCode == null || orderCode.isBlank()) {
      throw new IllegalArgumentException("Mã đơn hàng hoàn tiền không hợp lệ");
    }
    if (!inFlightRefundOrderCodes.add(orderCode.trim())) {
      throw new IllegalStateException(
          "Đơn hàng " + orderCode.trim() + " đang được xử lý hoàn tiền MoMo; vui lòng chờ kết quả");
    }
  }

  public void releaseRefundGuard(String orderCode) {
    if (orderCode != null && !orderCode.isBlank()) {
      inFlightRefundOrderCodes.remove(orderCode.trim());
    }
  }

  private <T> T executeInTx(Supplier<T> action) {
    if (transactionTemplate != null) {
      return transactionTemplate.execute(status -> action.get());
    }
    return action.get();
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

  private String requireField(Map<String, Object> payload, String fieldName, String errorMessage) {
    if (payload == null) {
      throw new IllegalArgumentException(errorMessage);
    }
    Object raw = payload.get(fieldName);
    if (raw == null) {
      throw new IllegalArgumentException(errorMessage);
    }
    String value = String.valueOf(raw).trim();
    if (value.isBlank() || "null".equalsIgnoreCase(value)) {
      throw new IllegalArgumentException(errorMessage);
    }
    return value;
  }

  private long parsePositiveAmount(String rawAmount, String errorMessage) {
    try {
      long parsed = Long.parseLong(rawAmount.trim());
      if (parsed <= 0) {
        throw new IllegalArgumentException(errorMessage);
      }
      return parsed;
    } catch (NumberFormatException ex) {
      throw new IllegalArgumentException(errorMessage);
    }
  }

  public MomoResponse createPayment(OrderDTO orderDTO) throws Exception {
    requireMomoConfigured();
    if (ipnUrl == null || ipnUrl.isBlank() || redirectUrl == null || redirectUrl.isBlank()) {
      throw new IllegalStateException(
          "Thiếu cấu hình URL phản hồi MoMo (MOMO_IPN_URL / MOMO_REDIRECT_URL)");
    }
    if (orderDTO == null
        || orderDTO.getOrderCode() == null
        || orderDTO.getOrderCode().isBlank()
        || orderDTO.getTotal() == null
        || orderDTO.getTotal() < 1000L) {
      throw new IllegalArgumentException(
          "Số tiền thanh toán MoMo không hợp lệ (tối thiểu 1.000 VNĐ)");
    }

    String requestId = UUID.randomUUID().toString();
    String orderId = orderDTO.getOrderCode().trim();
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

    try {
      MomoResponse response = restTemplate.postForObject(momoUrl, request, MomoResponse.class);
      if (response == null) {
        throw new IllegalStateException("Cổng thanh toán MoMo không trả về dữ liệu tạo giao dịch");
      }
      return response;
    } catch (RestClientException ex) {
      throw new IllegalStateException("Không thể kết nối cổng thanh toán MoMo", ex);
    }
  }

  private enum IpnStatus {
    PAID_OK,
    ALREADY_PROCESSED,
    NEEDS_REFUND_OUT_OF_STOCK,
    NEEDS_REFUND_LATE_CANCELLED
  }

  private record IpnTxResult(IpnStatus status, long orderTotal) {}

  public boolean handleSuccessfulPayment(Map<String, Object> payload) throws Exception {
    String orderId = requireField(payload, "orderId", "Mã đơn hàng MoMo không hợp lệ");
    String transId = requireField(payload, "transId", "Thiếu mã giao dịch MoMo (transId)");
    String resultCode = requireField(payload, "resultCode", "Thiếu mã kết quả MoMo (resultCode)");
    if (!"0".equals(resultCode)) {
      throw new IllegalArgumentException("Chỉ xử lý IPN MoMo thành công (resultCode=0)");
    }

    String amountStr = requireField(payload, "amount", "Thiếu số tiền thanh toán MoMo (amount)");
    long reportedAmount = parsePositiveAmount(amountStr, "Số tiền thanh toán MoMo không hợp lệ");

    String payloadPartnerCode =
        requireField(payload, "partnerCode", "Thiếu mã đối tác MoMo (partnerCode)");
    if (partnerCode != null && !partnerCode.isBlank() && !partnerCode.equals(payloadPartnerCode)) {
      throw new IllegalArgumentException("Mã đối tác MoMo (partnerCode) không khớp cấu hình");
    }

    // Giao dịch ngắn 1: khóa Order -> kiểm tra idempotency / trạng thái -> khóa Product & trừ kho
    // Giải phóng toàn bộ khóa DB trước khi gọi HTTP hoàn tiền ra ngoài (nếu cần)
    IpnTxResult txResult =
        executeInTx(
            () -> {
              Order order = orderRepository.findByOrderCodeForUpdate(orderId).orElse(null);
              if (order == null) {
                throw new IllegalStateException(
                    "Đơn hàng "
                        + orderId
                        + " không tồn tại hoặc đã hết hạn; cần đối soát hoàn tiền thủ công cho giao dịch MoMo "
                        + transId);
              }

              if (!"momo".equalsIgnoreCase(order.getPaymethod())) {
                throw new IllegalArgumentException(
                    "Phương thức thanh toán của đơn hàng không phải MoMo");
              }

              if (!Long.valueOf(reportedAmount).equals(order.getTotal())) {
                throw new IllegalArgumentException(
                    "Số tiền thanh toán MoMo không khớp với giá trị đơn hàng");
              }

              int currentStatus = order.getStatus() != null ? order.getStatus() : -1;
              boolean alreadyPaid = paymentRepository.existsByOrder_OrderCodeAndStatus(orderId, 1);

              // Đơn đã ở trạng thái đang xử lý / hoàn tất (0..3)
              if (currentStatus >= 0 && currentStatus <= 3) {
                if (alreadyPaid) {
                  return new IpnTxResult(IpnStatus.ALREADY_PROCESSED, order.getTotal());
                }
                throw new IllegalStateException(
                    "Trạng thái đơn hàng "
                        + orderId
                        + " không nhất quán với bản ghi thanh toán; cần đối soát");
              }

              // Đơn đã hủy hoặc trả hàng (4, 5)
              if (currentStatus == 4 || currentStatus == 5) {
                if (alreadyPaid) {
                  // IPN lặp của một đơn đã từng thanh toán trước khi bị hủy/trả -> bỏ qua an toàn
                  return new IpnTxResult(IpnStatus.ALREADY_PROCESSED, order.getTotal());
                }
                // IPN đến muộn cho đơn chưa thanh toán đã bị hủy -> lưu Payment(status=1) để giữ
                // dấu vết đối soát rồi gọi hoàn tiền ngoài lock
                paymentRepository.save(
                    Payment.builder()
                        .order(order)
                        .paymethod("momo")
                        .amount(order.getTotal())
                        .transactionId(transId)
                        .status(1)
                        .build());
                return new IpnTxResult(IpnStatus.NEEDS_REFUND_LATE_CANCELLED, order.getTotal());
              }

              // Đơn đang chờ thanh toán (status == -1)
              if (alreadyPaid) {
                return new IpnTxResult(IpnStatus.ALREADY_PROCESSED, order.getTotal());
              }

              // Gộp và khóa sản phẩm theo thứ tự productId cố định để tránh deadlock và trừ kho âm
              Map<String, Integer> requiredQuantities = new TreeMap<>();
              if (order.getItems() != null) {
                for (OrderDetail detail : order.getItems()) {
                  if (detail.getProduct() == null || detail.getProduct().getId() == null) {
                    throw new EntityNotFoundException("Sản phẩm trong đơn hàng không tìm thấy");
                  }
                  requiredQuantities.merge(
                      detail.getProduct().getId(), detail.getQuantity(), Integer::sum);
                }
              }

              Map<String, Product> lockedProducts = new HashMap<>(requiredQuantities.size());
              boolean enoughStock = true;

              for (Map.Entry<String, Integer> entry : requiredQuantities.entrySet()) {
                Product product =
                    productRepository
                        .findByIdForUpdate(entry.getKey())
                        .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));
                lockedProducts.put(entry.getKey(), product);
                if (!Integer.valueOf(1).equals(product.getStatus())
                    || product.getStock() == null
                    || entry.getValue() > product.getStock()) {
                  enoughStock = false;
                }
              }

              if (enoughStock) {
                for (Map.Entry<String, Integer> entry : requiredQuantities.entrySet()) {
                  Product product = lockedProducts.get(entry.getKey());
                  product.setStock(product.getStock() - entry.getValue());
                  productRepository.save(product);
                }
                order.setStatus(0);
                orderRepository.save(order);

                paymentRepository.save(
                    Payment.builder()
                        .order(order)
                        .paymethod("momo")
                        .amount(order.getTotal())
                        .transactionId(transId)
                        .status(1)
                        .build());

                if (order.getUser() != null && order.getUser().getId() != null) {
                  Cart cart = cartRepository.findByUserId(order.getUser().getId()).orElse(null);
                  if (cart != null) {
                    cartRepository.delete(cart);
                  }
                }

                return new IpnTxResult(IpnStatus.PAID_OK, order.getTotal());
              }

              // Không đủ tồn kho: KHÔNG xóa đơn hàng để bảo toàn dữ liệu đối soát.
              // Đánh dấu đơn đã hủy (status=4, không trừ kho) và lưu Payment(status=1) xác nhận đã
              // nhận tiền từ MoMo trước khi gọi hoàn tiền ngoài DB lock.
              order.setStatus(4);
              orderRepository.save(order);

              paymentRepository.save(
                  Payment.builder()
                      .order(order)
                      .paymethod("momo")
                      .amount(order.getTotal())
                      .transactionId(transId)
                      .status(1)
                      .build());

              return new IpnTxResult(IpnStatus.NEEDS_REFUND_OUT_OF_STOCK, order.getTotal());
            });

    if (txResult.status() == IpnStatus.PAID_OK
        || txResult.status() == IpnStatus.ALREADY_PROCESSED) {
      return true;
    }

    // Gọi API hoàn tiền MoMo NGOÀI DB lock (gửi đúng 1 lần, không tự retry để tránh hoàn trùng)
    acquireRefundGuard(orderId);
    try {
      Map<String, Object> refundPayload = new HashMap<>();
      refundPayload.put("orderId", orderId);
      refundPayload.put("amount", txResult.orderTotal());
      refundPayload.put("transId", transId);

      refundPayment(refundPayload);

      // Giao dịch ngắn 2: chỉ ghi nhận Payment(status=0) khi MoMo xác nhận resultCode == 0
      executeInTx(
          () -> {
            Order lockedOrder = orderRepository.findByOrderCodeForUpdate(orderId).orElse(null);
            if (lockedOrder != null
                && !paymentRepository.existsByOrder_OrderCodeAndStatus(orderId, 0)) {
              paymentRepository.save(
                  Payment.builder()
                      .order(lockedOrder)
                      .paymethod("momo")
                      .amount(lockedOrder.getTotal())
                      .transactionId(transId)
                      .status(0)
                      .build());
            }
            return null;
          });

      return false;
    } finally {
      releaseRefundGuard(orderId);
    }
  }

  public void refundPayment(Map<String, Object> payload) throws Exception {
    requireMomoConfigured();
    String originalOrderId = requireField(payload, "orderId", "Thiếu mã đơn hàng hoàn tiền MoMo");
    String transId = requireField(payload, "transId", "Thiếu mã giao dịch hoàn tiền MoMo");
    String amountStr = requireField(payload, "amount", "Thiếu số tiền hoàn tiền MoMo");
    long refundAmount = parsePositiveAmount(amountStr, "Số tiền hoàn tiền MoMo không hợp lệ");
    String amount = String.valueOf(refundAmount);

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

    Map<String, Object> response;
    try {
      @SuppressWarnings("unchecked")
      Map<String, Object> rawResponse =
          restTemplate.postForObject(refundUrl, requestBody, Map.class);
      response = rawResponse;
    } catch (RestClientException ex) {
      throw new IllegalStateException(
          "Không thể kết nối hoặc quá thời gian chờ phản hồi hoàn tiền MoMo; không tự động gửi lại để tránh hoàn trùng, cần đối soát thủ công",
          ex);
    }

    if (response == null || response.isEmpty()) {
      throw new IllegalStateException(
          "Cổng thanh toán MoMo không trả về dữ liệu xác nhận hoàn tiền; cần đối soát thủ công");
    }

    Object rawResultCode = response.get("resultCode");
    if (rawResultCode == null || !"0".equals(String.valueOf(rawResultCode).trim())) {
      throw new IllegalStateException("Hoàn tiền MoMo thất bại (resultCode=" + rawResultCode + ")");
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

    String signature = readOptionalField(payload, "signature");
    String orderId = readOptionalField(payload, "orderId");
    String resultCode = readOptionalField(payload, "resultCode");
    String transId = readOptionalField(payload, "transId");
    String amount = readOptionalField(payload, "amount");
    String payloadPartnerCode = readOptionalField(payload, "partnerCode");

    if (signature.isBlank()
        || orderId.isBlank()
        || resultCode.isBlank()
        || transId.isBlank()
        || amount.isBlank()
        || !partnerCode.equals(payloadPartnerCode)) {
      return false;
    }

    try {
      if (Long.parseLong(amount) <= 0) {
        return false;
      }
    } catch (NumberFormatException ex) {
      return false;
    }

    String extraData = readOptionalField(payload, "extraData");
    String message = readOptionalField(payload, "message");
    String orderInfo = readOptionalField(payload, "orderInfo");
    String orderType = readOptionalField(payload, "orderType");
    String payType = readOptionalField(payload, "payType");
    String requestId = readOptionalField(payload, "requestId");
    String responseTime = readOptionalField(payload, "responseTime");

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

  private String readOptionalField(Map<String, Object> payload, String key) {
    Object val = payload.get(key);
    return val != null ? String.valueOf(val) : "";
  }
}
