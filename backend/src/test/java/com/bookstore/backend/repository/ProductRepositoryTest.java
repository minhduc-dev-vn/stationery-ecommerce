package com.bookstore.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class ProductRepositoryTest {

  @Autowired private ProductRepository productRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private OrderDetailRepository orderDetailRepository;

  private Category category;
  private Brand brand;
  private Product pen;

  @BeforeEach
  void setup() {
    category =
        categoryRepository.save(
            Category.builder().name("Bút viết").slug("but-viet").status(1).build());

    brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    pen =
        productRepository.save(
            Product.builder()
                .name("Bút gel xanh 0,5 mm")
                .slug("but-gel-xanh-0-5-mm")
                .saleUnit("cây")
                .specification("1 bút bấm, mực xanh")
                .description("Bút gel viết êm")
                .price(10000L)
                .discount(1000L)
                .status(1)
                .stock(80)
                .category(category)
                .brand(brand)
                .build());
  }

  @Test
  void existsByCategory_shouldReturnTrue() {
    assertThat(productRepository.existsByCategory(category)).isTrue();
  }

  @Test
  void existsByBrand_shouldReturnTrue() {
    assertThat(productRepository.existsByBrand(brand)).isTrue();
  }

  @Test
  void findBySlugAndStatus_shouldReturnProduct() {
    var result = productRepository.findBySlugAndStatus("but-gel-xanh-0-5-mm", 1);
    assertThat(result).isPresent();
    assertThat(result.get().getName()).isEqualTo("Bút gel xanh 0,5 mm");
  }

  @Test
  void findCatalog_discountedOnly_shouldReturnDiscountedProducts() {
    productRepository.save(
        Product.builder()
            .name("Bút chì gỗ HB")
            .slug("but-chi-go-hb")
            .saleUnit("cây")
            .specification("1 bút, ruột HB")
            .description("Bút chì gỗ")
            .price(5000L)
            .discount(0L)
            .status(1)
            .stock(60)
            .category(category)
            .brand(brand)
            .build());

    Page<Product> page =
        productRepository.findCatalog(null, true, null, 1, null, null, PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(1);
    assertThat(page.getContent().get(0).getDiscount()).isEqualTo(1000L);
  }

  @Test
  void searchAdmin_shouldMatchBrandName() {
    Page<Product> page = productRepository.searchAdmin("nét mực", 1, PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(1);
    assertThat(page.getContent().get(0).getId()).isEqualTo(pen.getId());
  }

  @Test
  void searchAdmin_shouldMatchSpecification() {
    Page<Product> page = productRepository.searchAdmin("mực xanh", 1, PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(1);
    assertThat(page.getContent().get(0).getId()).isEqualTo(pen.getId());
  }

  @Test
  void findCatalogOrderByTotalSold_shouldIncludeProductsWithNonCompletedOrders() {
    Product paper =
        productRepository.save(
            Product.builder()
                .name("Giấy in A4 80 gsm")
                .slug("giay-in-a4-80-gsm")
                .saleUnit("ram")
                .specification("A4, 80 g/m², 500 tờ/ram")
                .description("Giấy in văn phòng")
                .price(80000L)
                .discount(0L)
                .status(1)
                .stock(25)
                .category(category)
                .brand(brand)
                .build());

    User user =
        userRepository.save(
            User.builder()
                .email("test@example.com")
                .fullname("Test User")
                .password("123")
                .role(3)
                .status(1)
                .build());

    Order deliveredOrder =
        orderRepository.save(
            Order.builder()
                .orderCode("OD001")
                .fullname("A")
                .phone("0901234567")
                .speaddress("123 Đường A")
                .city("TP.HCM")
                .ward("Phường 1")
                .paymethod("cod")
                .status(3)
                .total(45000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .product(pen)
            .order(deliveredOrder)
            .productName(pen.getName())
            .saleUnit(pen.getSaleUnit())
            .specification(pen.getSpecification())
            .price(10000L)
            .discount(1000L)
            .quantity(5)
            .build());

    Order cancelledOrder =
        orderRepository.save(
            Order.builder()
                .orderCode("OD002")
                .fullname("A")
                .phone("0901234567")
                .speaddress("123 Đường A")
                .city("TP.HCM")
                .ward("Phường 1")
                .paymethod("cod")
                .status(4)
                .total(800000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .product(paper)
            .order(cancelledOrder)
            .productName(paper.getName())
            .saleUnit(paper.getSaleUnit())
            .specification(paper.getSpecification())
            .price(80000L)
            .discount(0L)
            .quantity(10)
            .build());

    Page<Product> page =
        productRepository.findCatalogOrderByTotalSold(
            null, false, null, 1, 0L, 100000L, PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(2);
    assertThat(page.getContent().get(0).getId()).isEqualTo(pen.getId());
    assertThat(page.getContent().get(1).getId()).isEqualTo(paper.getId());
  }

  @Test
  void findCatalogOrderByEffectivePriceAsc_shouldSortByNetPrice() {
    productRepository.save(
        Product.builder()
            .name("Bộ bút nhớ dòng pastel")
            .slug("bo-but-nho-dong-pastel")
            .saleUnit("bộ")
            .specification("3 màu đầu vát")
            .description("Bút nhớ dòng")
            .price(36000L)
            .discount(6000L)
            .status(1)
            .stock(20)
            .category(category)
            .brand(brand)
            .build());

    Page<Product> page =
        productRepository.findCatalogOrderByEffectivePriceAsc(
            null, true, null, 1, 0L, 50000L, PageRequest.of(0, 10));

    assertThat(page.getContent()).hasSize(2);
    assertThat(page.getContent().get(0).getSlug()).isEqualTo("but-gel-xanh-0-5-mm"); // 9.000
    assertThat(page.getContent().get(1).getSlug()).isEqualTo("bo-but-nho-dong-pastel"); // 30.000
  }

  @Test
  void findCatalogOrderByEffectivePriceDesc_shouldFilterByPriceRangeAndCategory() {
    productRepository.save(
        Product.builder()
            .name("Bộ bút nhớ dòng pastel")
            .slug("bo-but-nho-dong-pastel")
            .saleUnit("bộ")
            .specification("3 màu đầu vát")
            .description("Bút nhớ dòng")
            .price(36000L)
            .discount(6000L)
            .status(1)
            .stock(20)
            .category(category)
            .brand(brand)
            .build());

    Page<Product> page =
        productRepository.findCatalogOrderByEffectivePriceDesc(
            "but-viet", false, null, 1, 8000L, 35000L, PageRequest.of(0, 10));

    assertThat(page.getContent()).hasSize(2);
    assertThat(page.getContent().get(0).getSlug()).isEqualTo("bo-but-nho-dong-pastel");
    assertThat(page.getContent().get(1).getSlug()).isEqualTo("but-gel-xanh-0-5-mm");
  }

  @Test
  void findByStatusInOrderByTotalSold_shouldReturnOnlyDeliveredBestsellers() {
    User user =
        userRepository.save(
            User.builder()
                .email("buyer@example.com")
                .fullname("Buyer")
                .password("123")
                .role(3)
                .status(1)
                .build());

    Order delivered =
        orderRepository.save(
            Order.builder()
                .orderCode("TOP001")
                .fullname("Buyer")
                .phone("0901234567")
                .speaddress("123")
                .city("HN")
                .ward("1")
                .paymethod("cod")
                .status(3)
                .total(27000L)
                .user(user)
                .build());

    orderDetailRepository.save(
        OrderDetail.builder()
            .product(pen)
            .order(delivered)
            .productName(pen.getName())
            .saleUnit(pen.getSaleUnit())
            .specification(pen.getSpecification())
            .price(10000L)
            .discount(1000L)
            .quantity(3)
            .build());

    Page<Product> page =
        productRepository.findByStatusInOrderByTotalSold(List.of(1), PageRequest.of(0, 12));

    assertThat(page.getContent()).hasSize(1);
    assertThat(page.getContent().get(0).getId()).isEqualTo(pen.getId());
  }
}
