package com.bookstore.backend.service;

import com.bookstore.backend.dto.CartDTO;
import com.bookstore.backend.dto.CartItemDTO;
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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {

  public static final int MAX_QUANTITY = 15;
  private static final Comparator<ProductImage> IMAGE_COMPARATOR =
      Comparator.comparing(
              ProductImage::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
          .thenComparing(ProductImage::getId, Comparator.nullsLast(Comparator.naturalOrder()));

  private final CartRepository cartRepository;
  private final CartItemRepository cartItemRepository;
  private final ProductRepository productRepository;
  private final UserRepository userRepository;

  public CartService(
      CartRepository cartRepository,
      CartItemRepository cartItemRepository,
      ProductRepository productRepository,
      UserRepository userRepository) {
    this.cartRepository = cartRepository;
    this.cartItemRepository = cartItemRepository;
    this.productRepository = productRepository;
    this.userRepository = userRepository;
  }

  public CartDTO getCartByUserId(String userId) {
    Cart cart =
        cartRepository
            .findByUserId(userId)
            .orElseThrow(() -> new EntityNotFoundException("Giỏ hàng không tìm thấy"));

    List<CartItemDTO> itemDTOs =
        cart.getItems() == null
            ? Collections.emptyList()
            : cart.getItems().stream()
                .map(
                    item -> {
                      Product product = item.getProduct();
                      List<String> images =
                          product.getImages() == null
                              ? Collections.emptyList()
                              : product.getImages().stream()
                                  .sorted(IMAGE_COMPARATOR)
                                  .map(ProductImage::getImage)
                                  .collect(Collectors.toList());

                      return CartItemDTO.builder()
                          .id(item.getId())
                          .productId(product.getId())
                          .name(product.getName())
                          .saleUnit(product.getSaleUnit())
                          .specification(product.getSpecification())
                          .slug(product.getSlug())
                          .images(images)
                          .price(product.getPrice() != null ? product.getPrice() : 0L)
                          .discount(product.getDiscount() != null ? product.getDiscount() : 0L)
                          .stock(product.getStock() != null ? product.getStock() : 0)
                          .quantity(item.getQuantity())
                          .build();
                    })
                .toList();

    return CartDTO.builder()
        .id(cart.getId())
        .userId(cart.getUser().getId())
        .createdAt(cart.getCreatedAt())
        .items(itemDTOs)
        .build();
  }

  @Transactional
  public void addItemToCart(String userId, String productId, int quantity) {
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Khách hàng không tìm thấy"));
    Product product =
        productRepository
            .findById(productId)
            .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

    if (quantity <= 0) {
      throw new IllegalArgumentException("Số lượng mua phải lớn hơn 0");
    }

    if (!Integer.valueOf(1).equals(product.getStatus())) {
      throw new IllegalStateException("Sản phẩm hiện không kinh doanh");
    }

    if (product.getStock() == null || product.getStock() <= 0) {
      throw new IllegalStateException("Sản phẩm đã hết hàng");
    }

    Cart cart =
        cartRepository
            .findByUserId(userId)
            .orElseGet(
                () -> {
                  Cart newCart = Cart.builder().user(user).createdAt(LocalDateTime.now()).build();
                  return cartRepository.save(newCart);
                });

    Optional<CartItem> existingItemOpt =
        cartItemRepository.findByCartIdAndProductId(cart.getId(), productId);

    if (existingItemOpt.isPresent()) {
      CartItem existingItem = existingItemOpt.get();
      int newQuantity = existingItem.getQuantity() + quantity;

      if (newQuantity > product.getStock()) {
        throw new IllegalStateException("Số lượng hiện có không đủ");
      }

      if (newQuantity > MAX_QUANTITY) {
        newQuantity = MAX_QUANTITY;
      }

      existingItem.setQuantity(newQuantity);
      cartItemRepository.save(existingItem);
    } else {
      int finalQuantity = Math.min(quantity, Math.min(product.getStock(), MAX_QUANTITY));

      CartItem newItem =
          CartItem.builder().cart(cart).product(product).quantity(finalQuantity).build();

      cartItemRepository.save(newItem);
    }
  }

  private void requireCartItemOwner(CartItem item, String currentUserId) {
    if (currentUserId == null
        || item.getCart() == null
        || item.getCart().getUser() == null
        || !currentUserId.equals(item.getCart().getUser().getId())) {
      throw new AccessDeniedException(
          "Bạn không có quyền thao tác với giỏ hàng của người dùng khác");
    }
  }

  @Transactional
  public void updateCartItemQuantity(String cartItemId, String currentUserId, int quantity) {
    CartItem item =
        cartItemRepository
            .findById(cartItemId)
            .orElseThrow(
                () -> new EntityNotFoundException("Sản phẩm trong giỏ hàng không tìm thấy"));

    requireCartItemOwner(item, currentUserId);

    if (quantity <= 0) {
      cartItemRepository.delete(item);
      return;
    }

    Product product = item.getProduct();
    if (!Integer.valueOf(1).equals(product.getStatus())) {
      throw new IllegalStateException("Sản phẩm hiện không kinh doanh");
    }

    if (product.getStock() == null || product.getStock() <= 0) {
      throw new IllegalStateException("Sản phẩm đã hết hàng");
    }

    int finalQuantity = Math.min(quantity, Math.min(product.getStock(), MAX_QUANTITY));
    item.setQuantity(finalQuantity);
    cartItemRepository.save(item);
  }

  @Transactional
  public void removeItemFromCart(String cartItemId, String currentUserId) {
    CartItem item =
        cartItemRepository
            .findById(cartItemId)
            .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy"));
    requireCartItemOwner(item, currentUserId);
    cartItemRepository.delete(item);
  }
}
