package com.bookstore.backend.repository;

import com.bookstore.backend.entities.CartItem;
import com.bookstore.backend.entities.Product;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, String> {
  boolean existsByProduct(Product product);

  Optional<CartItem> findByCartIdAndProductId(String cartId, String productId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("DELETE FROM CartItem ci WHERE ci.cart.user.id = :userId")
  void deleteByCartUserId(@Param("userId") String userId);
}
