package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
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
