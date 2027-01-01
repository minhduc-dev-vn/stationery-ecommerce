package com.bookstore.backend.repository;

import com.bookstore.backend.entities.CartItem;
import com.bookstore.backend.entities.Product;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, String> {
  boolean existsByProduct(Product product);

  Optional<CartItem> findByCartIdAndProductId(String cartId, String productId);
}
