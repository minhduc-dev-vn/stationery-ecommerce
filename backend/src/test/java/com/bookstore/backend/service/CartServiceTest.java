package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.CartDTO;
import com.bookstore.backend.entities.Cart;
import com.bookstore.backend.entities.CartItem;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.CartItemRepository;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class CartServiceTest {

  @Mock private CartRepository cartRepository;
  @Mock private CartItemRepository cartItemRepository;
  @Mock private ProductRepository productRepository;
  @Mock private UserRepository userRepository;

  @InjectMocks private CartService cartService;

  private User user;
  private Product product;
  private Cart cart;
  private CartItem item;

  @BeforeEach
  void setup() {
    user = User.builder().id("u1").email("a@gmail.com").build();

    product =
        Product.builder()
            .id("p1")
            .name("Bút gel xanh 0,5 mm")
            .slug("but-gel-xanh-0-5-mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .price(10000L)
            .discount(1000L)
            .stock(20)
            .status(1)
            .images(
                List.of(
                    ProductImage.builder()
                        .id("img1")
                        .image("/uploads/products/p1/img1.webp")
                        .createdAt(LocalDateTime.now().minusDays(2))
                        .build(),
                    ProductImage.builder()
                        .id("img2")
                        .image("/uploads/products/p1/img2.webp")
                        .createdAt(LocalDateTime.now().minusDays(1))
                        .build()))
            .build();

    item = CartItem.builder().id("ci1").product(product).quantity(3).build();

    cart =
        Cart.builder()
            .id("c1")
            .user(user)
            .createdAt(LocalDateTime.now())
            .items(new ArrayList<>(List.of(item)))
            .build();

    item.setCart(cart);
  }

  @Test
  void testGetCartByUserId_Success() {
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.of(cart));

    CartDTO result = cartService.getCartByUserId("u1");

    assertEquals("c1", result.getId());
    assertEquals(1, result.getItems().size());
    assertEquals("p1", result.getItems().get(0).getProductId());
    assertEquals("Bút gel xanh 0,5 mm", result.getItems().get(0).getName());
    assertEquals("cây", result.getItems().get(0).getSaleUnit());
    assertEquals("1 bút bấm, mực xanh", result.getItems().get(0).getSpecification());

    verify(cartRepository).findByUserId("u1");
  }

  @Test
  void testGetCartByUserId_NotFound() {
    when(cartRepository.findByUserId("u404")).thenReturn(Optional.empty());
    assertThrows(EntityNotFoundException.class, () -> cartService.getCartByUserId("u404"));
  }

  @Test
  void testAddItemToCart_UserNotFound() {
    when(userRepository.findById("u1")).thenReturn(Optional.empty());
    assertThrows(EntityNotFoundException.class, () -> cartService.addItemToCart("u1", "p1", 2));
  }

  @Test
  void testAddItemToCart_ProductNotFound() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.empty());
    assertThrows(EntityNotFoundException.class, () -> cartService.addItemToCart("u1", "p1", 2));
  }

  @Test
  void testAddItemToCart_InvalidQuantity() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));

    assertThrows(IllegalArgumentException.class, () -> cartService.addItemToCart("u1", "p1", 0));
  }

  @Test
  void testAddItemToCart_HiddenProductRejected() {
    product.setStatus(0);
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));

    assertThrows(IllegalStateException.class, () -> cartService.addItemToCart("u1", "p1", 1));
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void testAddItemToCart_OutOfStockRejected() {
    product.setStock(0);
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));

    assertThrows(IllegalStateException.class, () -> cartService.addItemToCart("u1", "p1", 1));
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void testAddItemToCart_CreateNewCart() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.empty());
    when(cartRepository.save(any(Cart.class)))
        .thenAnswer(
            inv -> {
              Cart c = inv.getArgument(0);
              c.setId("newCart");
              return c;
            });

    assertDoesNotThrow(() -> cartService.addItemToCart("u1", "p1", 2));
    verify(cartItemRepository).save(any());
  }

  @Test
  void testAddItemToCart_AddNewItem() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.of(cart));
    when(cartItemRepository.findByCartIdAndProductId("c1", "p1")).thenReturn(Optional.empty());

    assertDoesNotThrow(() -> cartService.addItemToCart("u1", "p1", 5));
    verify(cartItemRepository).save(any());
  }

  @Test
  void testAddItemToCart_UpdateExistingItem() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.of(cart));
    when(cartItemRepository.findByCartIdAndProductId("c1", "p1")).thenReturn(Optional.of(item));

    assertDoesNotThrow(() -> cartService.addItemToCart("u1", "p1", 2));
    verify(cartItemRepository).save(any());
    assertEquals(5, item.getQuantity());
  }

  @Test
  void testAddItemToCart_ExceedStock() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.of(cart));
    when(cartItemRepository.findByCartIdAndProductId("c1", "p1")).thenReturn(Optional.of(item));

    item.setQuantity(19);
    assertThrows(IllegalStateException.class, () -> cartService.addItemToCart("u1", "p1", 5));
  }

  @Test
  void testAddItemToCart_ExceedMaxLimit() {
    when(userRepository.findById("u1")).thenReturn(Optional.of(user));
    when(productRepository.findById("p1")).thenReturn(Optional.of(product));
    when(cartRepository.findByUserId("u1")).thenReturn(Optional.of(cart));
    when(cartItemRepository.findByCartIdAndProductId("c1", "p1")).thenReturn(Optional.of(item));

    item.setQuantity(10);
    product.setStock(20);

    assertDoesNotThrow(() -> cartService.addItemToCart("u1", "p1", 10));
    assertEquals(15, item.getQuantity());
  }

  @Test
  void testUpdateItem_NotFound() {
    when(cartItemRepository.findById("ci404")).thenReturn(Optional.empty());
    assertThrows(
        EntityNotFoundException.class, () -> cartService.updateCartItemQuantity("ci404", "u1", 5));
  }

  @Test
  void testUpdateItem_DifferentOwnerDenied() {
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));
    assertThrows(
        AccessDeniedException.class, () -> cartService.updateCartItemQuantity("ci1", "u2", 5));
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void testUpdateItem_RemoveWhenQuantityZero() {
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));
    assertDoesNotThrow(() -> cartService.updateCartItemQuantity("ci1", "u1", 0));
    verify(cartItemRepository).delete(item);
  }

  @Test
  void testUpdateItem_OutOfStockRejected() {
    product.setStock(0);
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));

    assertThrows(
        IllegalStateException.class, () -> cartService.updateCartItemQuantity("ci1", "u1", 2));
    verify(cartItemRepository, never()).save(any());
  }

  @Test
  void testUpdateItem_ExceedStock() {
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));
    item.getProduct().setStock(5);

    assertDoesNotThrow(() -> cartService.updateCartItemQuantity("ci1", "u1", 10));
    assertEquals(5, item.getQuantity());
    verify(cartItemRepository).save(item);
  }

  @Test
  void testUpdateItem_ExceedMaxLimit() {
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));
    assertDoesNotThrow(() -> cartService.updateCartItemQuantity("ci1", "u1", 50));
    assertEquals(15, item.getQuantity());
  }

  @Test
  void testUpdateItem_NormalUpdate() {
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));
    assertDoesNotThrow(() -> cartService.updateCartItemQuantity("ci1", "u1", 7));
    assertEquals(7, item.getQuantity());
    verify(cartItemRepository).save(item);
  }

  @Test
  void testRemoveItem_NotFound() {
    when(cartItemRepository.findById("ci404")).thenReturn(Optional.empty());
    assertThrows(
        EntityNotFoundException.class, () -> cartService.removeItemFromCart("ci404", "u1"));
  }

  @Test
  void testRemoveItem_DifferentOwnerDenied() {
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));
    assertThrows(AccessDeniedException.class, () -> cartService.removeItemFromCart("ci1", "u2"));
    verify(cartItemRepository, never()).delete(any());
  }

  @Test
  void testRemoveItem_Success() {
    when(cartItemRepository.findById("ci1")).thenReturn(Optional.of(item));
    assertDoesNotThrow(() -> cartService.removeItemFromCart("ci1", "u1"));
    verify(cartItemRepository).delete(item);
  }
}
