package com.bookstore.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class OrderRepositoryTest {

  @Autowired private OrderRepository orderRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private OrderDetailRepository orderDetailRepository;

  private User user;
  private Product product;

  @BeforeEach
  void setup() {
    user =
        userRepository.save(
            User.builder()
                .email("user@gmail.com")
                .fullname("User Test")
                .password("123")
                .role(3)
                .status(1)
                .build());

    Brand brand = brandRepository.save(Brand.builder().name("Nếp Giấy").slug("nep-giay").build());

    Category category =
        categoryRepository.save(
            Category.builder().name("Sổ tay và giấy").slug("so-tay-va-giay").status(1).build());

    product =
        productRepository.save(
            Product.builder()
                .name("Giấy in A4 80 gsm")
                .slug("giay-in-a4-80-gsm")
                .saleUnit("ram")
                .specification("A4, 80 g/m², 500 tờ/ram")
                .description("desc")
                .price(80000L)
                .discount(0L)
                .stock(25)
                .status(1)
                .brand(brand)
                .category(category)
                .build());
  }

  private Order createOrder(String code, int status, LocalDateTime createdAt) {
    return orderRepository.save(
        Order.builder()
            .orderCode(code)
            .fullname("Test")
            .phone("0901234567")
            .speaddress("A")
            .city("C")
            .ward("W")
            .paymethod("cod")
            .total(160000L)
            .status(status)
            .user(user)
            .createdAt(createdAt)
            .build());
  }

  private void addOrderDetail(Order order, int qty) {
    orderDetailRepository.save(
        OrderDetail.builder()
            .order(order)
            .product(product)
            .productName(product.getName())
            .saleUnit(product.getSaleUnit())
            .specification(product.getSpecification())
            .quantity(qty)
            .price(80000L)
            .discount(0L)
            .build());
  }

  @Test
  void existsByUser_shouldReturnTrue() {
    createOrder("OD1", 1, LocalDateTime.now());
    assertThat(orderRepository.existsByUser(user)).isTrue();
  }

  @Test
  void existsByUser_shouldReturnFalse() {
    assertThat(orderRepository.existsByUser(user)).isFalse();
  }

  @Test
  void findByOrderCodeContainingIgnoreCase_shouldReturnMatchingOrders() {
    createOrder("ABC001", 1, LocalDateTime.now());
    createOrder("XYZ001", 1, LocalDateTime.now());

    var result = orderRepository.findByOrderCodeContainingIgnoreCase("abc", PageRequest.of(0, 10));

    assertThat(result.getTotalElements()).isEqualTo(1);
  }

  @Test
  void findByUserIdAndOrderCode_shouldReturnOrder() {
    createOrder("OD999", 1, LocalDateTime.now());

    var found = orderRepository.findByUserIdAndOrderCode(user.getId(), "OD999");

    assertThat(found).isPresent();
  }

  @Test
  void findByStatus_shouldReturnCorrectOrders() {
    createOrder("O1", 3, LocalDateTime.now());
    createOrder("O2", 1, LocalDateTime.now());

    var result = orderRepository.findByStatus(3, PageRequest.of(0, 10));

    assertThat(result.getTotalElements()).isEqualTo(1);
  }

  @Test
  void findByCreatedAtBetween_shouldReturnCorrectOrders() {
    LocalDateTime now = LocalDateTime.now();

    createOrder("A", 1, now.minusDays(5));
    createOrder("B", 1, now.minusDays(2));
    createOrder("C", 1, now.plusDays(1));

    var result =
        orderRepository.findByCreatedAtBetween(
            now.minusDays(3), now.plusDays(2), PageRequest.of(0, 10));

    assertThat(result.getTotalElements()).isEqualTo(2);
  }

  @Test
  void sumTotalByStatus_shouldReturnCorrectSum() {
    createOrder("A", 3, LocalDateTime.now());
    createOrder("B", 3, LocalDateTime.now());
    createOrder("C", 1, LocalDateTime.now());

    Long total = orderRepository.sumTotalByStatus(3);

    assertThat(total).isEqualTo(320000L);
  }

  @Test
  void sumTotalByStatusAndCreatedAtBetween_shouldReturnCorrectSum() {
    LocalDateTime now = LocalDateTime.now();

    createOrder("A", 3, now.minusDays(3));
    createOrder("B", 3, now.plusDays(1));
    createOrder("C", 3, now.minusDays(10));

    Long total =
        orderRepository.sumTotalByStatusAndCreatedAtBetween(3, now.minusDays(5), now.plusDays(3));

    assertThat(total).isEqualTo(320000L);
  }

  @Test
  void sumQuantityByStatus_shouldReturnCorrectQuantity() {
    Order o1 = createOrder("A", 3, LocalDateTime.now());
    Order o2 = createOrder("B", 1, LocalDateTime.now());

    addOrderDetail(o1, 5);
    addOrderDetail(o2, 9);

    Long qty = orderRepository.sumQuantityByStatus(3);

    assertThat(qty).isEqualTo(5L);
  }

  @Test
  void sumQuantityByStatusAndCreatedAtBetween_shouldReturnCorrectQuantity() {
    LocalDateTime now = LocalDateTime.now();

    Order o1 = createOrder("A", 3, now.minusDays(2));
    Order o2 = createOrder("B", 3, now.plusDays(1));
    Order o3 = createOrder("C", 3, now.minusDays(10));

    addOrderDetail(o1, 4);
    addOrderDetail(o2, 6);
    addOrderDetail(o3, 99);

    Long qty =
        orderRepository.sumQuantityByStatusAndCreatedAtBetween(
            3, now.minusDays(5), now.plusDays(5));

    assertThat(qty).isEqualTo(10L);
  }

  @Test
  void findByOrderCode_shouldReturnOrder() {
    createOrder("SPECIAL123", 1, LocalDateTime.now());
    var order = orderRepository.findByOrderCode("SPECIAL123");

    assertThat(order).isPresent();
  }

  @Test
  void findByStatusAndCreatedAtBefore_shouldReturnCorrectOrders() {
    LocalDateTime now = LocalDateTime.now();

    createOrder("A", 0, now.minusDays(2));
    createOrder("B", 0, now.plusDays(5));

    var results = orderRepository.findByStatusAndCreatedAtBefore(0, now);

    assertThat(results).hasSize(1);
  }

  @Test
  void sumRange_respectsExactDayBoundaries_excludesNextDayAndDoesNotDoubleCountMultiItemOrders() {
    LocalDateTime start = LocalDateTime.of(2027, 1, 2, 0, 0, 0);
    LocalDateTime nextDay = LocalDateTime.of(2027, 1, 3, 0, 0, 0);

    // Đúng mốc 00:00:00 (được tính) - gồm 2 dòng OrderDetail (không được nhân đôi doanh thu)
    Order atMidnight = createOrder("DAY_START", 3, LocalDateTime.of(2027, 1, 2, 0, 0, 0));
    addOrderDetail(atMidnight, 2);
    addOrderDetail(atMidnight, 3);

    // Đúng mốc 23:59:59.999999 (được tính)
    Order atEndOfDay =
        createOrder("DAY_END", 3, LocalDateTime.of(2027, 1, 2, 23, 59, 59, 999_999_000));
    addOrderDetail(atEndOfDay, 4);

    // Đúng mốc 00:00:00 ngày kế tiếp (KHÔNG được tính vào ngày hôm nay)
    Order atNextDay = createOrder("NEXT_DAY", 3, LocalDateTime.of(2027, 1, 3, 0, 0, 0));
    addOrderDetail(atNextDay, 7);

    // Các trạng thái khác 3 (chờ thanh toán -1, đã hủy 4, trả hàng 5) KHÔNG được tính
    Order unpaid = createOrder("UNPAID", -1, LocalDateTime.of(2027, 1, 2, 12, 0, 0));
    addOrderDetail(unpaid, 10);
    Order cancelled = createOrder("CANCELLED", 4, LocalDateTime.of(2027, 1, 2, 13, 0, 0));
    addOrderDetail(cancelled, 10);
    Order returned = createOrder("RETURNED", 5, LocalDateTime.of(2027, 1, 2, 14, 0, 0));
    addOrderDetail(returned, 10);

    Long revenue = orderRepository.sumTotalByStatusAndCreatedAtRange(3, start, nextDay);
    Long quantity = orderRepository.sumQuantityByStatusAndCreatedAtRange(3, start, nextDay);

    // Mỗi đơn createOrder có total = 160000L -> 2 đơn hợp lệ = 320000L (không nhân đôi dù có 2
    // dòng)
    assertThat(revenue).isEqualTo(320000L);
    assertThat(quantity).isEqualTo(9L); // 2 + 3 + 4
  }
}
