package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.bookstore.backend.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class OrderService_UpdateOrderStatusTest {

  @Mock private OrderRepository orderRepository;
  @Mock private UserRepository userRepository;
  @Mock private ProductRepository productRepository;
  @Mock private CartRepository cartRepository;
  @Mock private PaymentRepository paymentRepository;
  @Mock private MomoService momoService;

  @InjectMocks private OrderService orderService;

  private Order order;
  private Product product;
  private Payment payment;

  @BeforeEach
  void setup() {
    product =
        Product.builder()
            .id("p1")
            .name("Giấy in A4 80 gsm")
            .saleUnit("ram")
            .specification("A4, 80 g/m², 500 tờ/ram")
            .stock(10)
            .build();

    OrderDetail detail =
        OrderDetail.builder()
            .id("d1")
            .product(product)
            .productName(product.getName())
            .saleUnit(product.getSaleUnit())
            .specification(product.getSpecification())
            .quantity(3)
            .price(80000L)
            .discount(0L)
            .build();

    order =
        Order.builder()
            .id("o1")
            .orderCode("ORD123")
            .status(1)
            .user(User.builder().id("u1").build())
            .items(List.of(detail))
            .total(240000L)
            .build();

    payment =
        Payment.builder()
            .id("p1")
            .order(order)
            .paymethod("momo")
            .transactionId("tx123")
            .status(1)
            .amount(240000L)
            .build();
  }

  @Test
  void testUpdateOrderStatus_OrderNotFound() {
    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> orderService.updateOrderStatus("o1", 3));
  }

  @Test
  void testUpdateOrderStatus_NormalFlow_NoRefund_NoStockChange() {
    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    OrderDTO result = orderService.updateOrderStatus("o1", 2);

    assertEquals(2, result.getStatus());
    assertEquals(10, product.getStock());

    try {
      verify(momoService, never()).refundPayment(anyMap());
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  @Test
  void testUpdateOrderStatus_RefundAndReturnStock() throws Exception {
    order.setPaymethod("momo");

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("ORD123", 0)).thenReturn(false);
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("ORD123", 1))
        .thenReturn(Optional.of(payment));
    when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    Mockito.doNothing().when(momoService).refundPayment(any());

    OrderDTO result = orderService.updateOrderStatus("o1", 4);

    assertEquals(13, product.getStock());
    verify(momoService).refundPayment(anyMap());
    verify(paymentRepository).save(any(Payment.class));
    assertEquals(4, result.getStatus());
  }

  @Test
  void testUpdateOrderStatus_ReturnStock_NoRefundWhenNotMomo() {
    order.setPaymethod("cod");

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    orderService.updateOrderStatus("o1", 5);

    assertEquals(13, product.getStock());
    try {
      verify(momoService, never()).refundPayment(any());
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  @Test
  void testUpdateOrderStatus_UnpaidOrderCancel_DoesNotRestock() {
    order.setStatus(-1);
    order.setPaymethod("momo");

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    OrderDTO result = orderService.updateOrderStatus("o1", 4);

    assertEquals(4, result.getStatus());
    assertEquals(10, product.getStock());
    verify(productRepository, never()).save(any());
  }

  @Test
  void testUpdateOrderStatus_RefundFails_ThrowsExceptionWithoutRestockOrPaymentRecord()
      throws Exception {
    order.setPaymethod("momo");

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("ORD123", 0)).thenReturn(false);
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("ORD123", 1))
        .thenReturn(Optional.of(payment));
    doThrow(new IllegalStateException("Hoàn tiền MoMo thất bại"))
        .when(momoService)
        .refundPayment(anyMap());

    assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus("o1", 4));
    assertEquals(10, product.getStock());
    assertEquals(1, order.getStatus());
    verify(productRepository, never()).save(any());
    verify(paymentRepository, never()).save(any());
    verify(orderRepository, never()).save(any());
  }

  @Test
  void testUpdateOrderStatus_AlreadyRefundedMomo_BlockedWithoutCallingMomo() throws Exception {
    order.setPaymethod("momo");

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("ORD123", 0)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> orderService.updateOrderStatus("o1", 4));
    verify(momoService, never()).refundPayment(anyMap());
    verify(productRepository, never()).save(any());
  }

  private MomoService createRealMomoService(RestTemplate restTemplate) {
    MomoService realMomo =
        new MomoService(orderRepository, cartRepository, productRepository, paymentRepository);
    realMomo.setRestTemplate(restTemplate);
    ReflectionTestUtils.setField(realMomo, "partnerCode", "TEST_PARTNER");
    ReflectionTestUtils.setField(realMomo, "accessKey", "TEST_ACCESS");
    ReflectionTestUtils.setField(realMomo, "secretKey", "TEST_SECRET_KEY");
    ReflectionTestUtils.setField(
        realMomo, "refundUrl", "https://test-payment.momo.vn/v2/gateway/api/refund");
    return realMomo;
  }

  @Test
  void testUpdateOrderStatus_MomoRefundTimeoutThenAdminRetries_BlocksSecondGatewayCall() {
    order.setPaymethod("momo");
    RestTemplate mockRest = mock(RestTemplate.class);
    when(mockRest.postForObject(
            eq("https://test-payment.momo.vn/v2/gateway/api/refund"), any(), eq(Map.class)))
        .thenThrow(new ResourceAccessException("Read timed out"));

    OrderService realFlowService =
        new OrderService(
            orderRepository,
            userRepository,
            productRepository,
            cartRepository,
            paymentRepository,
            createRealMomoService(mockRest));

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("ORD123", 0)).thenReturn(false);
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("ORD123", 1))
        .thenReturn(Optional.of(payment));

    // Lần 1: timeout -> không đổi trạng thái, không hoàn kho, không ghi Payment(status=0)
    assertThrows(IllegalStateException.class, () -> realFlowService.updateOrderStatus("o1", 4));

    // Lần 2: Admin thao tác lại -> bị chặn ngay ở guard UNKNOWN, không gọi MoMo thêm lần nào
    IllegalStateException retryEx =
        assertThrows(IllegalStateException.class, () -> realFlowService.updateOrderStatus("o1", 4));
    assertTrue(retryEx.getMessage().contains("chưa xác định được kết quả"));
    assertEquals(1, order.getStatus());
    assertEquals(10, product.getStock());
    verify(mockRest, times(1))
        .postForObject(
            eq("https://test-payment.momo.vn/v2/gateway/api/refund"), any(), eq(Map.class));
    verify(paymentRepository, never()).save(any());
  }

  @Test
  void testUpdateOrderStatus_MomoRefundSucceeded_SecondCallBlockedEvenBeforeDbPaymentVisible() {
    order.setPaymethod("momo");
    RestTemplate mockRest = mock(RestTemplate.class);
    when(mockRest.postForObject(
            eq("https://test-payment.momo.vn/v2/gateway/api/refund"), any(), eq(Map.class)))
        .thenAnswer(
            inv -> {
              @SuppressWarnings("unchecked")
              Map<String, Object> req = (Map<String, Object>) inv.getArgument(1);
              return Map.of(
                  "partnerCode", req.get("partnerCode"),
                  "orderId", req.get("orderId"),
                  "requestId", req.get("requestId"),
                  "amount", Long.parseLong(String.valueOf(req.get("amount"))),
                  "transId", 888999001L,
                  "resultCode", 0,
                  "message", "Success");
            });

    OrderService realFlowService =
        new OrderService(
            orderRepository,
            userRepository,
            productRepository,
            cartRepository,
            paymentRepository,
            createRealMomoService(mockRest));

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    // Giả lập cả hai lần đều chưa thấy Payment(status=0) trong DB lúc chuẩn bị
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("ORD123", 0)).thenReturn(false);
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("ORD123", 1))
        .thenReturn(Optional.of(payment));
    when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    OrderDTO first = realFlowService.updateOrderStatus("o1", 4);
    assertEquals(4, first.getStatus());
    assertEquals(13, product.getStock());

    // Đặt lại status=1 giả lập request thứ 2 đã chuẩn bị trước khi request 1 hoàn tất
    order.setStatus(1);
    IllegalStateException secondEx =
        assertThrows(IllegalStateException.class, () -> realFlowService.updateOrderStatus("o1", 4));
    assertTrue(secondEx.getMessage().contains("đã được hoàn tiền MoMo thành công"));
    assertEquals(13, product.getStock());
    verify(mockRest, times(1))
        .postForObject(
            eq("https://test-payment.momo.vn/v2/gateway/api/refund"), any(), eq(Map.class));
  }

  @Test
  void testUpdateOrderStatus_MomoRefundZeroWithInvalidResponse_NoRestockNoPaymentAndBlocksRetry() {
    order.setPaymethod("momo");
    RestTemplate mockRest = mock(RestTemplate.class);
    when(mockRest.postForObject(
            eq("https://test-payment.momo.vn/v2/gateway/api/refund"), any(), eq(Map.class)))
        .thenAnswer(
            inv -> {
              @SuppressWarnings("unchecked")
              Map<String, Object> req = (Map<String, Object>) inv.getArgument(1);
              return Map.of(
                  "partnerCode",
                  req.get("partnerCode"),
                  "orderId",
                  req.get("orderId"),
                  "requestId",
                  req.get("requestId"),
                  "amount",
                  1000L, // sai so với 240000L
                  "transId",
                  888999002L,
                  "resultCode",
                  0);
            });

    OrderService realFlowService =
        new OrderService(
            orderRepository,
            userRepository,
            productRepository,
            cartRepository,
            paymentRepository,
            createRealMomoService(mockRest));

    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(paymentRepository.existsByOrder_OrderCodeAndStatus("ORD123", 0)).thenReturn(false);
    when(paymentRepository.findFirstByOrder_OrderCodeAndStatus("ORD123", 1))
        .thenReturn(Optional.of(payment));

    assertThrows(IllegalStateException.class, () -> realFlowService.updateOrderStatus("o1", 4));
    assertThrows(IllegalStateException.class, () -> realFlowService.updateOrderStatus("o1", 4));

    assertEquals(1, order.getStatus());
    assertEquals(10, product.getStock());
    verify(mockRest, times(1))
        .postForObject(
            eq("https://test-payment.momo.vn/v2/gateway/api/refund"), any(), eq(Map.class));
    verify(paymentRepository, never()).save(any());
    verify(productRepository, never()).save(any());
    verify(orderRepository, never()).save(any());
  }

  @Test
  void testCancelOrderByCustomer_CodPendingRestocks() {
    order.setStatus(0);
    order.setPaymethod("cod");
    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    OrderDTO result = orderService.cancelOrderByCustomer("o1", "u1");

    assertEquals(4, result.getStatus());
    assertEquals(13, product.getStock());
    verify(productRepository).save(product);
  }

  @Test
  void testCancelOrderByCustomer_DifferentOwnerDenied() {
    order.setStatus(0);
    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));

    assertThrows(
        AccessDeniedException.class, () -> orderService.cancelOrderByCustomer("o1", "u-other"));
  }

  @Test
  void testCancelOrderByCustomer_ConfirmedOrderRejected() {
    order.setStatus(1);
    order.setPaymethod("cod");
    when(orderRepository.findByIdForUpdate("o1")).thenReturn(Optional.of(order));

    assertThrows(IllegalStateException.class, () -> orderService.cancelOrderByCustomer("o1", "u1"));
  }

  @Test
  void testGetOrderByIdForUser_DifferentOwnerDenied() {
    when(orderRepository.findById("o1")).thenReturn(Optional.of(order));

    assertThrows(AccessDeniedException.class, () -> orderService.getOrderByIdForUser("o1", "u2"));
  }

  @Test
  void testGetOrderByOrderCodeForMomoPayment_RejectsOtherOwnerAndNonPending() {
    order.setPaymethod("momo");
    order.setStatus(-1);
    when(orderRepository.findByOrderCode("ORD123")).thenReturn(Optional.of(order));

    assertThrows(
        AccessDeniedException.class,
        () -> orderService.getOrderByOrderCodeForMomoPayment("ORD123", "u2"));

    order.setStatus(0);
    assertThrows(
        IllegalStateException.class,
        () -> orderService.getOrderByOrderCodeForMomoPayment("ORD123", "u1"));
  }
}
