package com.bookstore.backend.repository;

import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderDetailRepository extends JpaRepository<OrderDetail, String> {
  boolean existsByProduct(Product product);

  @Query(
      """
      SELECT SUM(od.quantity)
      FROM OrderDetail od
      WHERE od.product.id = :productId AND od.order.status = 3
      """)
  Long findTotalSoldByProduct(@Param("productId") String productId);
}
