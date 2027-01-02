package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.CreateOrderItemRequest;
import com.bookstore.backend.dto.CreateOrderRequest;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.entities.Cart;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.utils.ValidationUtils;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class OrderService_CreateOrderTest {

  @Mock private OrderRepository orderRepository;
  @Mock private UserRepository userRepository;
  @Mock private ProductRepository productRepository;
  @Mock private CartRepository cartRepository;
  @Mock private PaymentRepository paymentRepository;
  @Mock private MomoService momoService;

  @InjectMocks private OrderService orderService;

  private User user;
  private Product product;
  private CreateOrderRequest orderRequest;
  private CreateOrderItemRequest itemRequest;

  @BeforeEach
  void setup() {
    user = User.builder().id("u1").email("test@gmail.com").build();

    product =
        Product.builder()
            .id("p1")
            .name("Bút gel xanh 0,5 mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .price(10000L)
            .discount(1000L)
            .stock(80)
            .status(1)
            .build();

    itemRequest = CreateOrderItemRequest.builder().productId("p1").quantity(2).build();

    orderRequest =
        CreateOrderRequest.builder()
            .fullname("Nguyễn Văn A")
            .phone("0912345678")
            .speaddress("123A Đường 1")
            .city("TP.HCM")
            .ward("Phường 1")
            .paymethod("cod")
            .items(List.of(itemRequest))
            .build();
  }

  @Test
  void testCreateOrder_UserNotFound() {
    when(userRepository.findById("u1")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> orderService.createOrder(orderRequest, "u1"));
  }

  @Test
  void testCreateOrder_InvalidPhone() {
    orderRequest.setPhone("abc123");
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone("abc123")).thenReturn(false);

      assertThrows(
          IllegalArgumentException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_EmptyItemsRejected() {
    orderRequest.setItems(List.of());
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(
          IllegalArgumentException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_ProductNotFound() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.empty());

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(
          EntityNotFoundException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_HiddenProductRejected() {
    product.setStatus(0);
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(IllegalStateException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_QuantityExceedsStock() {
    product.setStock(5);
    itemRequest.setQuantity(10); // trong giới hạn 1..15 nhưng vượt tồn kho 5
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(
          IllegalArgumentException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_MaxQuantity15Allowed() {
    itemRequest.setQuantity(15);
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.empty());
    when(orderRepository.save(any()))
        .thenAnswer(
            inv -> {
              Order o = inv.getArgument(0);
              o.setId("order15");
              return o;
            });

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      OrderDTO result = orderService.createOrder(orderRequest, "u1");

      assertEquals(15, result.getItems().get(0).getQuantity());
      assertEquals(135000L, result.getTotal());
      assertEquals(65, product.getStock());
    }
  }

  @Test
  void testCreateOrder_QuantityExceedsMax15Rejected() {
    itemRequest.setQuantity(16);
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(
          IllegalArgumentException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_DuplicateProductIdsMergedWithinLimit15() {
    orderRequest.setItems(
        List.of(
            CreateOrderItemRequest.builder().productId("p1").quantity(7).build(),
            CreateOrderItemRequest.builder().productId("p1").quantity(8).build()));

    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.empty());
    when(orderRepository.save(any()))
        .thenAnswer(
            inv -> {
              Order o = inv.getArgument(0);
              o.setId("orderMerged");
              return o;
            });

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      OrderDTO result = orderService.createOrder(orderRequest, "u1");

      assertEquals(1, result.getItems().size());
      assertEquals(15, result.getItems().get(0).getQuantity());
      assertEquals(135000L, result.getTotal());
      assertEquals(65, product.getStock());
    }
  }

  @Test
  void testCreateOrder_DuplicateProductIdsExceedLimit15Rejected() {
    orderRequest.setItems(
        List.of(
            CreateOrderItemRequest.builder().productId("p1").quantity(10).build(),
            CreateOrderItemRequest.builder().productId("p1").quantity(6).build()));

    when(userRepository.findById("u1")).thenReturn(Optional.of(user));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(
          IllegalArgumentException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_DuplicateProductIdsOverflowRejected() {
    orderRequest.setItems(
        List.of(
            CreateOrderItemRequest.builder().productId("p1").quantity(Integer.MAX_VALUE).build(),
            CreateOrderItemRequest.builder().productId("p1").quantity(2).build()));

    when(userRepository.findById("u1")).thenReturn(Optional.of(user));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(
          IllegalArgumentException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_MoneyOverflowRejected() {
    product.setPrice(Long.MAX_VALUE / 2);
    product.setDiscount(0L);
    itemRequest.setQuantity(3);

    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      assertThrows(
          IllegalArgumentException.class, () -> orderService.createOrder(orderRequest, "u1"));
    }
  }

  @Test
  void testCreateOrder_COD_DeductStock_AndDeleteCart() {
    Cart cart = Cart.builder().id("c1").user(user).build();

    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.of(cart));
    when(orderRepository.save(any()))
        .thenAnswer(
            inv -> {
              Order o = inv.getArgument(0);
              o.setId("order1");
              return o;
            });

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      OrderDTO result = orderService.createOrder(orderRequest, "u1");

      assertNotNull(result);
      assertEquals("order1", result.getId());
      assertEquals(2, result.getItems().get(0).getQuantity());
      assertEquals("Bút gel xanh 0,5 mm", result.getItems().get(0).getName());
      assertEquals("cây", result.getItems().get(0).getSaleUnit());
      assertEquals("1 bút bấm, mực xanh", result.getItems().get(0).getSpecification());

      assertEquals(78, product.getStock());
      verify(cartRepository).delete(cart);
    }
  }

  @Test
  void testCreateOrder_CalculateTotalFromDatabasePriceCorrectly() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findByIdForUpdate("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.empty());
    when(orderRepository.save(any()))
        .thenAnswer(
            inv -> {
              Order o = inv.getArgument(0);
              o.setId("oid");
              return o;
            });

    try (MockedStatic<ValidationUtils> mocked = Mockito.mockStatic(ValidationUtils.class)) {
      mocked.when(() -> ValidationUtils.validatePhone(anyString())).thenReturn(true);

      OrderDTO result = orderService.createOrder(orderRequest, "u1");

      // (10.000 - 1.000) * 2 = 18.000
      assertEquals(18000L, result.getTotal());
      assertEquals(10000L, result.getItems().get(0).getPrice());
      assertEquals(1000L, result.getItems().get(0).getDiscount());
    }
  }
}
