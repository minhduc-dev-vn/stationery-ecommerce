package com.bookstore.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Cart;
import com.bookstore.backend.entities.CartItem;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class CartItemRepositoryTest {

  @Autowired private CartItemRepository cartItemRepository;
  @Autowired private CartRepository cartRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;

  private Cart cart;
  private Product product;
  private Category category;
  private Brand brand;

  @BeforeEach
  void setup() {
    User user =
        userRepository.save(
            User.builder()
                .email("test@gmail.com")
                .fullname("Test User")
                .password("123456")
                .role(3)
                .status(1)
                .build());

    cart = cartRepository.save(Cart.builder().user(user).build());

    category =
        categoryRepository.save(
            Category.builder().name("Bút viết").slug("but-viet").status(1).build());

    brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    product =
        productRepository.save(
            Product.builder()
                .name("Bút gel xanh 0,5 mm")
                .slug("but-gel-xanh-0-5-mm")
                .saleUnit("cây")
                .specification("1 bút bấm, mực xanh")
                .description("Mô tả")
                .price(10000L)
                .discount(1000L)
                .status(1)
                .stock(50)
                .category(category)
                .brand(brand)
                .build());

    cartItemRepository.save(CartItem.builder().cart(cart).product(product).quantity(2).build());
  }

  @Test
  void existsByProduct_shouldReturnTrue() {
    assertThat(cartItemRepository.existsByProduct(product)).isTrue();
  }

  @Test
  void existsByProduct_shouldReturnFalse_ifProductNotInCart() {
    Product otherProduct =
        productRepository.save(
            Product.builder()
                .name("Bút chì gỗ HB")
                .slug("but-chi-go-hb")
                .saleUnit("cây")
                .specification("1 bút, ruột HB")
                .description("Mô tả")
                .price(5000L)
                .discount(0L)
                .status(1)
                .stock(30)
                .category(category)
                .brand(brand)
                .build());

    assertThat(cartItemRepository.existsByProduct(otherProduct)).isFalse();
  }

  @Test
  void findByCartIdAndProductId_shouldReturnCartItem() {
    Optional<CartItem> found =
        cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId());

    assertThat(found).isPresent();
    assertThat(found.get().getQuantity()).isEqualTo(2);
  }

  @Test
  void findByCartIdAndProductId_shouldReturnEmpty_whenWrongIds() {
    Optional<CartItem> notFound = cartItemRepository.findByCartIdAndProductId("wrong", "wrong");

    assertThat(notFound).isNotPresent();
  }
}
