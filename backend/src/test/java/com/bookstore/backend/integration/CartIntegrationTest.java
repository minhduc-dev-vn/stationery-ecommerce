package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.*;
import com.bookstore.backend.repository.*;
import com.bookstore.backend.utils.JwtUtils;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CartIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private UserRepository userRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private CategoryRepository categoryRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private CartRepository cartRepository;
  @Autowired private OrderDetailRepository orderDetailRepository;
  @Autowired private ProductImageRepository productImageRepository;
  @Autowired private CartItemRepository cartItemRepository;
  @Autowired private JwtUtils jwtUtils;

  private User user;
  private String bearerToken;
  private Product product;
  private Cart cart;
  private CartItem item;
  private Category category;
  private Brand brand;

  @BeforeEach
  void setup() {
    cartItemRepository.deleteAll();
    cartRepository.deleteAll();
    productImageRepository.deleteAll();
    orderDetailRepository.deleteAll();
    productRepository.deleteAll();
    categoryRepository.deleteAll();
    brandRepository.deleteAll();
    userRepository.deleteAll();

    user =
        userRepository.save(
            User.builder()
                .email("test@gmail.com")
                .fullname("Test User")
                .password("123456")
                .role(3)
                .status(1)
                .build());
    bearerToken = "Bearer " + jwtUtils.generateToken(user);

    brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    category =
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
                .status(1)
                .price(10000L)
                .discount(1000L)
                .stock(20)
                .brand(brand)
                .category(category)
                .build());

    cart = cartRepository.save(Cart.builder().user(user).createdAt(LocalDateTime.now()).build());
    item =
        cartItemRepository.save(CartItem.builder().cart(cart).product(product).quantity(3).build());
  }

  @Test
  void addItemToCart_shouldIncreaseQuantity() throws Exception {
    mockMvc
        .perform(
            post("/api/cart")
                .header("Authorization", bearerToken)
                .param("userId", user.getId())
                .param("productId", product.getId())
                .param("quantity", "2"))
        .andExpect(status().isOk());

    CartItem updated =
        cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId()).orElseThrow();

    assertThat(updated.getQuantity()).isEqualTo(5);
  }

  @Test
  void addItemToCart_shouldCreateCartItemWhenNotExists() throws Exception {
    cartItemRepository.deleteAll();

    mockMvc
        .perform(
            post("/api/cart")
                .header("Authorization", bearerToken)
                .param("userId", user.getId())
                .param("productId", product.getId())
                .param("quantity", "4"))
        .andExpect(status().isOk());

    CartItem created =
        cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId()).orElseThrow();

    assertThat(created.getQuantity()).isEqualTo(4);
  }

  @Test
  void addItemToCart_shouldLimitMax15() throws Exception {
    item.setQuantity(14);
    cartItemRepository.save(item);

    product.setStock(999);
    productRepository.save(product);

    mockMvc
        .perform(
            post("/api/cart")
                .header("Authorization", bearerToken)
                .param("userId", user.getId())
                .param("productId", product.getId())
                .param("quantity", "10"))
        .andExpect(status().isOk());

    CartItem updated =
        cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId()).orElseThrow();

    assertThat(updated.getQuantity()).isEqualTo(15);
  }

  @Test
  void addItemToCart_outOfStockOrHidden_shouldReturn409() throws Exception {
    Product outOfStock =
        productRepository.save(
            Product.builder()
                .name("Kéo văn phòng 17 cm")
                .slug("keo-van-phong-17-cm")
                .saleUnit("cái")
                .specification("Lưỡi thép, tay cầm nhựa")
                .description("desc")
                .status(1)
                .price(28000L)
                .discount(0L)
                .stock(0)
                .brand(brand)
                .category(category)
                .build());

    mockMvc
        .perform(
            post("/api/cart")
                .header("Authorization", bearerToken)
                .param("userId", user.getId())
                .param("productId", outOfStock.getId())
                .param("quantity", "1"))
        .andExpect(status().isConflict());

    assertThat(cartItemRepository.findByCartIdAndProductId(cart.getId(), outOfStock.getId()))
        .isEmpty();
  }

  @Test
  void updateCartItemQuantity_shouldUpdateQuantity() throws Exception {
    mockMvc
        .perform(
            put("/api/cart/item/{id}", item.getId())
                .header("Authorization", bearerToken)
                .param("quantity", "7"))
        .andExpect(status().isOk());

    CartItem updated = cartItemRepository.findById(item.getId()).orElseThrow();
    assertThat(updated.getQuantity()).isEqualTo(7);
  }

  @Test
  void updateCartItemQuantity_shouldDeleteWhenZero() throws Exception {
    mockMvc
        .perform(
            put("/api/cart/item/{id}", item.getId())
                .header("Authorization", bearerToken)
                .param("quantity", "0"))
        .andExpect(status().isOk());

    assertThat(cartItemRepository.findById(item.getId())).isEmpty();
  }

  @Test
  void removeItemFromCart_shouldDeleteItem() throws Exception {
    mockMvc
        .perform(delete("/api/cart/item/{id}", item.getId()).header("Authorization", bearerToken))
        .andExpect(status().isOk());

    assertThat(cartItemRepository.findById(item.getId())).isNotPresent();
  }
}
