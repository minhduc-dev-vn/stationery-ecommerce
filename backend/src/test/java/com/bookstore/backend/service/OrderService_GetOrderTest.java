package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class OrderService_GetOrderTest {

  @Mock private OrderRepository orderRepository;
  @Mock private UserRepository userRepository;
  @Mock private ProductRepository productRepository;
  @Mock private CartRepository cartRepository;
  @Mock private PaymentRepository paymentRepository;
  @Mock private MomoService momoService;

  @InjectMocks private OrderService orderService;

  private Order order;

  @BeforeEach
  void setup() {
    User user = User.builder().id("u1").email("test@mail.com").build();

    Product product =
        Product.builder()
            .id("p1")
            .name("Bút gel mới đổi tên")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .stock(10)
            .build();

    OrderDetail detail =
        OrderDetail.builder()
            .product(product)
            .productName("Bút gel xanh 0,5 mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .quantity(2)
            .price(10000L)
            .discount(1000L)
            .build();

    order =
        Order.builder()
            .id("o1")
            .orderCode("ABC123")
            .fullname("John")
            .phone("0912345678")
            .user(user)
            .items(List.of(detail))
            .total(18000L)
            .status(0)
            .createdAt(LocalDateTime.now())
            .build();
  }

  @Test
  void testGetOrderById_Success_UsesSnapshotFields() {
    when(orderRepository.findById("o1")).thenReturn(Optional.of(order));

    OrderDTO dto = orderService.getOrderById("o1");

    assertEquals("o1", dto.getId());
    assertEquals("John", dto.getFullname());
    assertEquals("Bút gel xanh 0,5 mm", dto.getItems().get(0).getName());
    assertEquals("cây", dto.getItems().get(0).getSaleUnit());
  }

  @Test
  void testGetOrderById_NotFound() {
    when(orderRepository.findById("o1")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> orderService.getOrderById("o1"));
  }

  @Test
  void testGetOrderByUserAndCode_Success() {
    when(orderRepository.findByUserIdAndOrderCode("u1", "ABC123")).thenReturn(Optional.of(order));

    OrderDTO dto = orderService.getOrderByUserAndCode("u1", "ABC123");

    assertEquals("ABC123", dto.getOrderCode());
  }

  @Test
  void testGetOrderByUserAndCode_NotFound() {
    when(orderRepository.findByUserIdAndOrderCode("u1", "ABC123")).thenReturn(Optional.empty());

    assertThrows(
        EntityNotFoundException.class, () -> orderService.getOrderByUserAndCode("u1", "ABC123"));
  }

  @Test
  void testGetOrderByOrderCode_Success() {
    when(orderRepository.findByOrderCode("ABC123")).thenReturn(Optional.of(order));

    OrderDTO dto = orderService.getOrderByOrderCode("ABC123");
    assertEquals("ABC123", dto.getOrderCode());
  }

  @Test
  void testGetOrderByOrderCode_NotFound() {
    when(orderRepository.findByOrderCode("ABC123")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> orderService.getOrderByOrderCode("ABC123"));
  }

  @Test
  void testGetOrdersByUserAndStatus_Filtered() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
    Page<Order> page = new PageImpl<>(List.of(order));

    when(orderRepository.findByUserIdAndStatus("u1", 0, pageable)).thenReturn(page);

    Page<OrderDTO> result = orderService.getOrdersByUserAndStatus("u1", 1, 10, 0);

    assertEquals(1, result.getTotalElements());
  }

  @Test
  void testGetOrdersByUserAndStatus_NoStatus() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
    Page<Order> page = new PageImpl<>(List.of(order));

    when(orderRepository.findByUserIdAndStatusGreaterThanEqual("u1", 0, pageable)).thenReturn(page);

    Page<OrderDTO> result = orderService.getOrdersByUserAndStatus("u1", 1, 10, null);

    assertEquals(1, result.getTotalElements());
  }

  @Test
  void testGetTotalRevenue() {
    when(orderRepository.sumTotalByStatus(3)).thenReturn(98000L);
    assertEquals(98000L, orderService.getTotalRevenue());
  }

  @Test
  void testGetTotalRevenue_Null() {
    when(orderRepository.sumTotalByStatus(3)).thenReturn(null);
    assertEquals(0L, orderService.getTotalRevenue());
  }

  @Test
  void testGetTotalSoldQuantity() {
    when(orderRepository.sumQuantityByStatus(3)).thenReturn(20L);
    assertEquals(20L, orderService.getTotalSoldQuantity());
  }

  @Test
  void testGetTotalSoldQuantity_Null() {
    when(orderRepository.sumQuantityByStatus(3)).thenReturn(null);
    assertEquals(0L, orderService.getTotalSoldQuantity());
  }

  @Test
  void testGetTodayRevenue() {
    // 2027-01-01T17:30:00Z = 2027-01-02 00:30:00 +07:00 (đã sang ngày 02/01 tại Việt Nam dù UTC
    // vẫn là ngày 01/01)
    orderService.setClock(
        Clock.fixed(Instant.parse("2027-01-01T17:30:00Z"), OrderService.VIETNAM_ZONE));
    when(orderRepository.sumTotalByStatusAndCreatedAtRange(
            eq(3),
            eq(LocalDateTime.of(2027, 1, 2, 0, 0, 0)),
            eq(LocalDateTime.of(2027, 1, 3, 0, 0, 0))))
        .thenReturn(98000L);

    assertEquals(98000L, orderService.getTodayRevenue());
  }

  @Test
  void testGetTodayRevenue_Null() {
    when(orderRepository.sumTotalByStatusAndCreatedAtRange(eq(3), any(), any())).thenReturn(null);

    assertEquals(0L, orderService.getTodayRevenue());
  }

  @Test
  void testGetTodaySoldQuantity() {
    orderService.setClock(
        Clock.fixed(Instant.parse("2027-01-02T16:59:59Z"), OrderService.VIETNAM_ZONE));
    // 16:59:59Z = 23:59:59 +07:00 (vẫn thuộc ngày 02/01 tại Việt Nam)
    when(orderRepository.sumQuantityByStatusAndCreatedAtRange(
            eq(3),
            eq(LocalDateTime.of(2027, 1, 2, 0, 0, 0)),
            eq(LocalDateTime.of(2027, 1, 3, 0, 0, 0))))
        .thenReturn(10L);

    assertEquals(10L, orderService.getTodaySoldQuantity());
  }

  @Test
  void testGetTodaySoldQuantity_Null() {
    when(orderRepository.sumQuantityByStatusAndCreatedAtRange(eq(3), any(), any()))
        .thenReturn(null);

    assertEquals(0L, orderService.getTodaySoldQuantity());
  }

  @Test
  void testCleanupUnpaidOrders_RespectsExact90MinuteCutoffWithFixedClock() {
    // 2027-01-02 10:00:00 +07:00 -> ngưỡng 90 phút là 08:30:00 +07:00
    orderService.setClock(
        Clock.fixed(Instant.parse("2027-01-02T03:00:00Z"), OrderService.VIETNAM_ZONE));
    LocalDateTime expectedCutoff = LocalDateTime.of(2027, 1, 2, 8, 30, 0);

    Order expiredOrder =
        Order.builder()
            .id("exp1")
            .orderCode("EXP001")
            .status(-1)
            .createdAt(LocalDateTime.of(2027, 1, 2, 8, 29, 59))
            .build();
    Order paidMeanwhile =
        Order.builder()
            .id("exp2")
            .orderCode("EXP002")
            .status(0)
            .createdAt(LocalDateTime.of(2027, 1, 2, 8, 0, 0))
            .build();

    when(orderRepository.findByStatusAndCreatedAtBefore(-1, expectedCutoff))
        .thenReturn(List.of(expiredOrder, paidMeanwhile));
    when(orderRepository.findByIdForUpdate("exp1")).thenReturn(Optional.of(expiredOrder));
    when(orderRepository.findByIdForUpdate("exp2")).thenReturn(Optional.of(paidMeanwhile));
    when(paymentRepository.existsByOrder_Id("exp1")).thenReturn(false);

    orderService.cleanupUnpaidOrders();

    verify(orderRepository).delete(expiredOrder);
    verify(orderRepository, never()).delete(paidMeanwhile);
  }

  @Test
  void testGetAllOrders_RejectsStartAfterEnd() {
    java.time.LocalDate start = java.time.LocalDate.of(2027, 1, 10);
    java.time.LocalDate end = java.time.LocalDate.of(2027, 1, 5);

    assertThrows(
        IllegalArgumentException.class,
        () -> orderService.getAllOrders(1, 12, null, null, start, end));
  }

  @Test
  void testGetAllOrders_TrimsKeywordAndDelegatesToFindAdminOrders() {
    Page<Order> page = new PageImpl<>(List.of(order));
    when(orderRepository.findAdminOrders(
            eq("0912345678"), eq(0), any(), any(), any(Pageable.class)))
        .thenReturn(page);

    Page<OrderDTO> result =
        orderService.getAllOrders(
            1,
            12,
            "  0912345678  ",
            0,
            java.time.LocalDate.of(2027, 1, 1),
            java.time.LocalDate.of(2027, 1, 31));

    assertEquals(1, result.getTotalElements());
    assertEquals("ABC123", result.getContent().get(0).getOrderCode());
  }
}
