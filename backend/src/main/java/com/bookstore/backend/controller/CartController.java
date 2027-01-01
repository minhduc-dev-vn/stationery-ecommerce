package com.bookstore.backend.controller;

import com.bookstore.backend.dto.CartDTO;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.service.CartService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

  private final CartService cartService;

  public CartController(CartService cartService) {
    this.cartService = cartService;
  }

  @GetMapping("/me")
  public ResponseEntity<CartDTO> getMyCart() {
    CartDTO cart = cartService.getCartByUserId(SecurityUtils.requireCurrentUserId());
    return ResponseEntity.ok(cart);
  }

  @GetMapping("/{userId}")
  public ResponseEntity<CartDTO> getCartByUserId(@PathVariable String userId) {
    SecurityUtils.requireCurrentUserMatches(userId);
    CartDTO cart = cartService.getCartByUserId(userId);
    return ResponseEntity.ok(cart);
  }

  @PostMapping
  public ResponseEntity<Void> addItemToCart(
      @RequestParam(required = false) String userId,
      @RequestParam String productId,
      @RequestParam int quantity) {
    String currentUserId = SecurityUtils.requireCurrentUserId();
    if (userId != null && !userId.isBlank()) {
      SecurityUtils.requireCurrentUserMatches(userId);
    }
    cartService.addItemToCart(currentUserId, productId, quantity);
    return ResponseEntity.ok().build();
  }

  // items trong cart
  @PutMapping("/item/{cartItemId}")
  public ResponseEntity<Void> updateCartItemQuantity(
      @PathVariable String cartItemId, @RequestParam int quantity) {
    cartService.updateCartItemQuantity(cartItemId, SecurityUtils.requireCurrentUserId(), quantity);
    return ResponseEntity.ok().build();
  }

  @DeleteMapping("/item/{cartItemId}")
  public ResponseEntity<Void> removeItemFromCart(@PathVariable String cartItemId) {
    cartService.removeItemFromCart(cartItemId, SecurityUtils.requireCurrentUserId());
    return ResponseEntity.ok().build();
  }
}
