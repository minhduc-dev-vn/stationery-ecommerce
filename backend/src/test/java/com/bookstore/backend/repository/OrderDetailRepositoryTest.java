package com.bookstore.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class OrderDetailRepositoryTest {

  @Autowired private OrderDetailRepository orderDetailRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private UserRepository userRepository;

  private Product product;
  private User user;

  @BeforeEach
  void setup() {
    user =
        userRepository.save(
            User.builder()
                .email("test@gmail.com")
                .fullname("Test User")
                .password("123")
                .role(3)
                .status(1)
                .build());

    Brand brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    Category category =
        categoryRepository.save(
            Category.builder().name("Bút viết").slug("but-viet").status(1).build());

    product =
        productRepository.save(
            Product.builder()
                .name("Bút gel xanh 0,5 mm")
                .slug("but-gel-xanh-0-5-mm")
                .saleUnit("cây")
                .specification("1 bút bấm, mực xanh")
                .description("desc")
                .price(10000L)
                .discount(1000L)
                .stock(50)
                .status(1)
                .category(category)
                .brand(brand)
                .build());
  }

  @Test
  void existsByProduct_shouldReturnTrue_whenOrderDetailExists() {
    Order order =
        orderRepository.save(
            Order.builder()
                .orderCode("OD1")
                .fullname("User")
                .phone("0901234567")
                .speaddress("Addr")
                .city("City")
                .ward("Ward")
                .paymethod("cod")
                .status(3)
                .total(18000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .product(product)
            .order(order)
            .productName(product.getName())
            .saleUnit(product.getSaleUnit())
            .specification(product.getSpecification())
            .quantity(2)
            .price(10000L)
            .discount(1000L)
            .build());

    assertThat(orderDetailRepository.existsByProduct(product)).isTrue();
  }

  @Test
  void existsByProduct_shouldReturnFalse_whenNoOrderDetail() {
    assertThat(orderDetailRepository.existsByProduct(product)).isFalse();
  }

  @Test
  void findTotalSoldByProduct_shouldReturnCorrectSum() {
    Order order1 =
        orderRepository.save(
            Order.builder()
                .orderCode("OD1")
                .fullname("User1")
                .phone("0901234567")
                .speaddress("A")
                .city("C")
                .ward("W")
                .paymethod("cod")
                .status(3)
                .total(27000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .order(order1)
            .product(product)
            .productName(product.getName())
            .saleUnit(product.getSaleUnit())
            .specification(product.getSpecification())
            .quantity(3)
            .price(10000L)
            .discount(1000L)
            .build());

    Order order2 =
        orderRepository.save(
            Order.builder()
                .orderCode("OD2")
                .fullname("User2")
                .phone("0901234568")
                .speaddress("B")
                .city("C2")
                .ward("W2")
                .paymethod("cod")
                .status(1)
                .total(45000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .order(order2)
            .product(product)
            .productName(product.getName())
            .saleUnit(product.getSaleUnit())
            .specification(product.getSpecification())
            .quantity(5)
            .price(10000L)
            .discount(1000L)
            .build());

    Long totalSold = orderDetailRepository.findTotalSoldByProduct(product.getId());

    assertThat(totalSold).isEqualTo(3L);
  }

  @Test
  void findTotalSoldByProduct_shouldReturnNull_whenNoCompletedOrders() {
    Long totalSold = orderDetailRepository.findTotalSoldByProduct(product.getId());

    assertThat(totalSold).isNull();
  }
}
