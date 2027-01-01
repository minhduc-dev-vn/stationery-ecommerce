package com.bookstore.backend.repository;

import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, String> {
  boolean existsByProduct(Product product);

  long countByProduct(Product product);

  void deleteByProduct(Product product);

  List<ProductImage> findByProduct(Product product);
}
