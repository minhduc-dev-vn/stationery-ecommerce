package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.MomoRequest;
import com.bookstore.backend.dto.MomoResponse;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Payment;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductRepository;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.codec.binary.Hex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class MomoServiceTest {

  private static final String PARTNER_CODE = "TEST_PARTNER";
  private static final String ACCESS_KEY = "TEST_ACCESS";
  private static final String SECRET_KEY = "TEST_SECRET_KEY_FOR_UNIT_TESTING";
  private static final String CREATE_URL = "https://test-payment.momo.vn/v2/gateway/api/create";
  private static final String REFUND_URL = "https://test-payment.momo.vn/v2/gateway/api/refund";
  private static final String IPN_URL = "http://localhost:8081/api/payment/momo/ipn";
  private static final String REDIRECT_URL = "http://localhost:8081/api/payment/momo/redirect";

  @Mock private OrderRepository orderRepository;
  @Mock private CartRepository cartRepository;
  @Mock private ProductRepository productRepository;
  @Mock private PaymentRepository paymentRepository;
  @Mock private RestTemplate restTemplate;

  private MomoService momoService;
  private Product product;
  private Order pendingOrder;

  @BeforeEach
  void setUp() {
    momoService =
        new MomoService(orderRepository, cartRepository, productRepository, paymentRepository);
    momoService.setRestTemplate(restTemplate);
    ReflectionTestUtils.setField(momoService, "partnerCode", PARTNER_CODE);
    ReflectionTestUtils.setField(momoService, "accessKey", ACCESS_KEY);
    ReflectionTestUtils.setField(momoService, "secretKey", SECRET_KEY);
    ReflectionTestUtils.setField(momoService, "momoUrl", CREATE_URL);
    ReflectionTestUtils.setField(momoService, "refundUrl", REFUND_URL);
    ReflectionTestUtils.setField(momoService, "ipnUrl", IPN_URL);
    ReflectionTestUtils.setField(momoService, "redirectUrl", REDIRECT_URL);

    product =
        Product.builder()
            .id("p1")
            .name("Bút gel xanh 0,5 mm")
            .stock(5)
            .status(1)
            .price(10000L)
            .discount(1000L)
            .build();

    OrderDetail detail =
        OrderDetail.builder()
            .id("d1")
            .product(product)
            .productName(product.getName())
            .quantity(2)
            .price(10000L)
            .discount(1000L)
            .build();

    pendingOrder =
        Order.builder()
            .id("o1")
            .orderCode("MOMO01")
            .paymethod("momo")
            .status(-1)
            .total(18000L)
            .user(User.builder().id("u1").build())
            .items(List.of(detail))
            .build();
  }

  private String sign(String raw) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(SECRET_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return Hex.encodeHexString(mac.doFinal(raw.getBytes(StandardCharsets.UTF_8)));
  }

  private Map<String, Object> buildSignedIpn(
      String orderId, String amount, String transId, String resultCode, String partner)
      throws Exception {
    Map<String, Object> payload = new HashMap<>();
    payload.put("partnerCode", partner);
    payload.put("orderId", orderId);
    payload.put("requestId", "req-1");
    payload.put("amount", amount);
    payload.put("orderInfo", "Thanh toan don hang Goc But " + orderId);
    payload.put("orderType", "momo_wallet");
    payload.put("transId", transId);
    payload.put("resultCode", resultCode);
    payload.put("message", "Successful.");
    payload.put("payType", "qr");
    payload.put("responseTime", "1700000000000");
    payload.put("extraData", "");

    String rawSignature =
        "accessKey="
            + ACCESS_KEY
            + "&amount="
            + amount
            + "&extraData="
            + "&message=Successful."
            + "&orderId="
            + orderId
            + "&orderInfo=Thanh toan don hang Goc But "
            + orderId
            + "&orderType=momo_wallet"
            + "&partnerCode="
            + partner
            + "&payType=qr"
            + "&requestId=req-1"
            + "&responseTime=1700000000000"
            + "&resultCode="
            + resultCode
            + "&transId="
            + transId;
    payload.put("signature", sign(rawSignature));
    return payload;
  }

  // Kịch bản 7: Kiểm tra cấu hình application-stationery.properties và URL ipn/redirect + chữ ký
  @Test
  void createPayment_withStationeryProperties_usesDistinctIpnAndRedirectUrlsAndValidSignature()
      throws Exception {
    Properties props = new Properties();
    try (InputStream in =
        getClass().getClassLoader().getResourceAsStream("application-stationery.properties")) {
      props.load(in);
    }

    String ipnExpr = props.getProperty("momo.ipn-url");
    String redirectExpr = props.getProperty("momo.redirect-url");
    assertTrue(ipnExpr.contains("MOMO_IPN_URL"));
    assertTrue(ipnExpr.endsWith("/api/payment/momo/ipn}"));
    assertTrue(redirectExpr.contains("MOMO_REDIRECT_URL"));
    assertTrue(redirectExpr.endsWith("/api/payment/momo/redirect}"));

    when(restTemplate.postForObject(eq(CREATE_URL), any(MomoRequest.class), eq(MomoResponse.class)))
        .thenReturn(MomoResponse.builder().resultCode(0).payUrl("https://momo.test/pay").build());

    OrderDTO dto = OrderDTO.builder().orderCode("MOMO01").total(98000L).build();
    MomoResponse resp = momoService.createPayment(dto);
    assertEquals(0, resp.getResultCode());

    ArgumentCaptor<MomoRequest> captor = ArgumentCaptor.forClass(MomoRequest.class);
    verify(restTemplate).postForObject(eq(CREATE_URL), captor.capture(), eq(MomoResponse.class));
    MomoRequest sent = captor.getValue();

    assertEquals(IPN_URL, sent.getIpnUrl());
    assertEquals(REDIRECT_URL, sent.getRedirectUrl());

    String expectedRaw =
        "accessKey="
            + ACCESS_KEY
            + "&amount=98000"
            + "&extraData="
            + "&ipnUrl="
            + IPN_URL
            + "&orderId=MOMO01"
            + "&orderInfo=Thanh toan don hang Goc But MOMO01"
            + "&partnerCode="
            + PARTNER_CODE
            + "&redirectUrl="
            + REDIRECT_URL
            + "&requestId="
            + sent.getRequestId()
            + "&requestType=captureWallet";
    assertEquals(sign(expectedRaw), sent.getSignature());
  }

  // Kịch bản 5: IPN sai chữ ký, sai partnerCode, thiếu trường bắt buộc hoặc sai số tiền
  @Test
  void validateSignature_rejectsBadSignatureWrongPartnerOrMissingFields() throws Exception {
    Map<String, Object> valid = buildSignedIpn("MOMO01", "18000", "9001", "0", PARTNER_CODE);
    assertTrue(momoService.validateSignature(valid));

    Map<String, Object> badSig = new HashMap<>(valid);
    badSig.put("signature", "tampered");
    assertFalse(momoService.validateSignature(badSig));

    Map<String, Object> wrongPartner =
        buildSignedIpn("MOMO01", "18000", "9001", "0", "OTHER_PARTNER");
    assertFalse(momoService.validateSignature(wrongPartner));

    Map<String, Object> missingTransId = new HashMap<>(valid);
    missingTransId.remove("transId");
    assertFalse(momoService.validateSignature(missingTransId));

    Map<String, Object> missingAmount = new HashMap<>(valid);
    missingAmount.remove("amount");
    assertFalse(momoService.validateSignature(missingAmount));
  }

  @Test
  void handleSuccessfulPayment_wrongAmountOrNonMomo_makesZeroChanges() throws Exception {
    when(orderRepository.findByOrderCodeForUpdate("MOMO01")).thenReturn(Optional.of(pendingOrder));

    Map<String, Object> wrongAmount = buildSignedIpn("MOMO01", "99999", "9001", "0", PARTNER_CODE);
    assertThrows(
        IllegalArgumentException.class, () -> momoService.handleSuccessfulPayment(wrongAmount));

    pendingOrder.setPaymethod("cod");
    Map<String, Object> rightAmount = buildSignedIpn("MOMO01", "18000", "9001", "0", PARTNER_CODE);
    assertThrows(
        IllegalArgumentException.class, () -> momoService.handleSuccessfulPayment(rightAmount));

    assertEquals(5, product.getStock());
    verify(paymentRepository, never()).save(any());
    verify(orderRepository, never()).save(any());
  }

  // Kịch bản 6: Hoàn tiền nhận null, rỗng, thiếu resultCode, resultCode != 0 hoặc timeout
  @Test
  void refundPayment_rejectsNullEmptyMissingCodeNonZeroAndTimeout() {
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class))).thenReturn(null);
    assertThrows(
        IllegalStateException.class,
        () ->
            momoService.refundPayment(
                Map.of("orderId", "MOMO_NULL", "transId", "9001", "amount", 18000L)));

    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class))).thenReturn(Map.of());
    assertThrows(
        IllegalStateException.class,
        () ->
            momoService.refundPayment(
                Map.of("orderId", "MOMO_EMPTY", "transId", "9001", "amount", 18000L)));

    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenReturn(Map.of("message", "missing code"));
    assertThrows(
        IllegalStateException.class,
        () ->
            momoService.refundPayment(
                Map.of("orderId", "MOMO_NOCODE", "transId", "9001", "amount", 18000L)));

    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenReturn(Map.of("resultCode", 1006, "message", "Failed"));
    assertThrows(
        IllegalStateException.class,
        () ->
            momoService.refundPayment(
                Map.of("orderId", "MOMO_ERR", "transId", "9001", "amount", 18000L)));

    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenThrow(new ResourceAccessException("Read timed out"));
    assertThrows(
        IllegalStateException.class,
        () ->
            momoService.refundPayment(
                Map.of("orderId", "MOMO_TIMEOUT", "transId", "9001", "amount", 18000L)));
  }

  // Sau khi hoàn tiền bị timeout (chưa xác định kết quả), lần gọi tiếp theo cho cùng orderId
  // phải bị chặn ngay mà không gửi thêm request hoàn tiền mới lên MoMo
  @Test
  void refundPayment_afterTimeout_blocksSubsequentAttemptWithoutCallingMomoAgain() {
    Map<String, Object> payload =
        Map.of("orderId", "MOMO_TIMEOUT_RETRY", "transId", "9100", "amount", 18000L);
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenThrow(new ResourceAccessException("Read timed out"));

    assertThrows(IllegalStateException.class, () -> momoService.refundPayment(payload));

    IllegalStateException secondEx =
        assertThrows(IllegalStateException.class, () -> momoService.refundPayment(payload));
    assertTrue(secondEx.getMessage().contains("chưa xác định được kết quả"));
    verify(restTemplate, times(1)).postForObject(eq(REFUND_URL), any(), eq(Map.class));
  }

  // Sau khi hoàn tiền thành công (resultCode=0), lần gọi lặp cho cùng orderId phải bị chặn
  @Test
  void refundPayment_afterSuccess_blocksSubsequentCallWithoutCallingMomoAgain() throws Exception {
    Map<String, Object> payload =
        Map.of("orderId", "MOMO_OK_ONCE", "transId", "9101", "amount", 18000L);
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenReturn(Map.of("resultCode", 0, "message", "Success"));

    momoService.refundPayment(payload);

    IllegalStateException secondEx =
        assertThrows(IllegalStateException.class, () -> momoService.refundPayment(payload));
    assertTrue(secondEx.getMessage().contains("đã được hoàn tiền MoMo thành công"));
    verify(restTemplate, times(1)).postForObject(eq(REFUND_URL), any(), eq(Map.class));
  }

  // Mã lỗi lạ / chưa nhận diện (không thuộc danh sách từ chối xác định) phải giữ trạng thái
  // UNKNOWN_RECONCILIATION_REQUIRED và chặn lần gọi lại (chỉ gọi HTTP refund đúng 1 lần)
  @Test
  void refundPayment_unrecognizedResultCode_keepsUnknownGuardAndBlocksRetry() {
    Map<String, Object> payload =
        Map.of("orderId", "MOMO_UNKNOWN_CODE", "transId", "9102", "amount", 18000L);
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenReturn(Map.of("resultCode", 9999, "message", "Unrecognized gateway state"));

    IllegalStateException firstEx =
        assertThrows(IllegalStateException.class, () -> momoService.refundPayment(payload));
    assertTrue(firstEx.getMessage().contains("chưa xác định"));

    IllegalStateException secondEx =
        assertThrows(IllegalStateException.class, () -> momoService.refundPayment(payload));
    assertTrue(secondEx.getMessage().contains("chưa xác định được kết quả"));
    verify(restTemplate, times(1)).postForObject(eq(REFUND_URL), any(), eq(Map.class));
  }

  // Mã từ chối xác định (ví dụ 1080 - MoMo chắc chắn chưa hoàn tiền) mới giải phóng guard
  @Test
  void refundPayment_definiteRejectionCode_releasesGuardForControlledRetry() throws Exception {
    Map<String, Object> payload =
        Map.of("orderId", "MOMO_DEFINITE_REJECT", "transId", "9103", "amount", 18000L);
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenReturn(Map.of("resultCode", 1080, "message", "Refund rejected"))
        .thenReturn(Map.of("resultCode", 0, "message", "Success"));

    IllegalStateException firstEx =
        assertThrows(IllegalStateException.class, () -> momoService.refundPayment(payload));
    assertTrue(firstEx.getMessage().contains("bị từ chối"));

    momoService.refundPayment(payload);
    verify(restTemplate, times(2)).postForObject(eq(REFUND_URL), any(), eq(Map.class));
  }

  // Không xóa đơn hàng khi hết tồn kho; giữ Order(status=4) + Payment(status=1) để đối soát;
  // chỉ lưu Payment(status=0) khi MoMo xác nhận resultCode=0.
  @Test
  void handleSuccessfulPayment_outOfStock_preservesOrderAndOnlySavesRefundOnVerifiedSuccess()
      throws Exception {
    product.setStock(1); // cần 2 nhưng chỉ còn 1
    when(orderRepository.findByOrderCodeForUpdate("MOMO01")).thenReturn(Optional.of(pendingOrder));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("MOMO01", 1))
        .thenReturn(Optional.empty());
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("MOMO01", 0)).thenReturn(false);
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenReturn(Map.of("resultCode", 0, "message", "Success"));

    Map<String, Object> ipn = buildSignedIpn("MOMO01", "18000", "9002", "0", PARTNER_CODE);
    boolean fulfilled = momoService.handleSuccessfulPayment(ipn);

    assertFalse(fulfilled);
    assertEquals(4, pendingOrder.getStatus());
    assertEquals(1, product.getStock());
    verify(orderRepository, never()).delete(any());

    ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
    verify(paymentRepository, times(2)).save(paymentCaptor.capture());
    assertEquals(1, paymentCaptor.getAllValues().get(0).getStatus());
    assertEquals(0, paymentCaptor.getAllValues().get(1).getStatus());
  }

  @Test
  void handleSuccessfulPayment_outOfStockAndRefundTimeout_doesNotRecordFakeRefundSuccess()
      throws Exception {
    product.setStock(0);
    when(orderRepository.findByOrderCodeForUpdate("MOMO01")).thenReturn(Optional.of(pendingOrder));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("MOMO01", 1))
        .thenReturn(Optional.empty());
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenThrow(new ResourceAccessException("Read timed out"));

    Map<String, Object> ipn = buildSignedIpn("MOMO01", "18000", "9003", "0", PARTNER_CODE);
    assertThrows(IllegalStateException.class, () -> momoService.handleSuccessfulPayment(ipn));

    assertEquals(4, pendingOrder.getStatus());
    verify(orderRepository, never()).delete(any());

    ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
    verify(paymentRepository, times(1)).save(paymentCaptor.capture());
    assertEquals(1, paymentCaptor.getValue().getStatus());
  }

  // IPN đến muộn cho đơn đã hủy chưa từng thanh toán: không âm thầm coi là thành công
  @Test
  void handleSuccessfulPayment_lateIpnOnCancelledUnpaidOrder_triggersRefundInsteadOfSilentSuccess()
      throws Exception {
    pendingOrder.setStatus(4);
    when(orderRepository.findByOrderCodeForUpdate("MOMO01")).thenReturn(Optional.of(pendingOrder));
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("MOMO01", 1))
        .thenReturn(Optional.empty());
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("MOMO01", 0)).thenReturn(false);
    when(restTemplate.postForObject(eq(REFUND_URL), any(), eq(Map.class)))
        .thenReturn(Map.of("resultCode", 0));

    Map<String, Object> ipn = buildSignedIpn("MOMO01", "18000", "9004", "0", PARTNER_CODE);
    boolean fulfilled = momoService.handleSuccessfulPayment(ipn);

    assertFalse(fulfilled);
    assertEquals(5, product.getStock());
    verify(restTemplate, times(1)).postForObject(eq(REFUND_URL), any(), eq(Map.class));
    verify(paymentRepository, times(2)).save(any(Payment.class));
  }

  // IPN lặp hợp lệ cùng transId cho đơn đã thanh toán -> idempotent no-op
  @Test
  void handleSuccessfulPayment_duplicateIpnWithSameTransId_isIdempotentNoOp() throws Exception {
    pendingOrder.setStatus(0);
    Payment recordedPaid =
        Payment.builder()
            .id("pay1")
            .order(pendingOrder)
            .paymethod("momo")
            .amount(18000L)
            .transactionId("9005")
            .status(1)
            .build();
    when(orderRepository.findByOrderCodeForUpdate("MOMO01")).thenReturn(Optional.of(pendingOrder));
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("MOMO01", 1))
        .thenReturn(Optional.of(recordedPaid));

    Map<String, Object> ipn = buildSignedIpn("MOMO01", "18000", "9005", "0", PARTNER_CODE);
    assertTrue(momoService.handleSuccessfulPayment(ipn));

    assertEquals(5, product.getStock());
    assertEquals("9005", recordedPaid.getTransactionId());
    verify(paymentRepository, never()).save(any());
    verify(restTemplate, never()).postForObject(anyString(), any(), any());
  }

  // IPN khác transId trên đơn đã có Payment thành công -> báo lỗi đối soát, không trừ kho, không
  // tự hoàn tiền và giữ nguyên Payment cũ
  @Test
  void handleSuccessfulPayment_conflictingTransIdOnPaidOrder_throwsReconciliationWithoutMutations()
      throws Exception {
    pendingOrder.setStatus(0);
    Payment recordedPaid =
        Payment.builder()
            .id("pay1")
            .order(pendingOrder)
            .paymethod("momo")
            .amount(18000L)
            .transactionId("9005")
            .status(1)
            .build();
    when(orderRepository.findByOrderCodeForUpdate("MOMO01")).thenReturn(Optional.of(pendingOrder));
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("MOMO01", 1))
        .thenReturn(Optional.of(recordedPaid));

    Map<String, Object> conflictingIpn =
        buildSignedIpn("MOMO01", "18000", "9999", "0", PARTNER_CODE);
    IllegalStateException ex =
        assertThrows(
            IllegalStateException.class, () -> momoService.handleSuccessfulPayment(conflictingIpn));

    assertTrue(ex.getMessage().contains("đối soát"));
    assertEquals(5, product.getStock());
    assertEquals(0, pendingOrder.getStatus());
    assertEquals("9005", recordedPaid.getTransactionId());
    verify(paymentRepository, never()).save(any());
    verify(orderRepository, never()).save(any());
    verify(restTemplate, never()).postForObject(anyString(), any(), any());
  }
}
