package com.bookstore.backend.repository;

import com.bookstore.backend.entities.Brand;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BrandRepository extends JpaRepository<Brand, String> {
  Optional<Brand> findByName(String name);

  Optional<Brand> findBySlug(String slug);

  Page<Brand> findByNameContainingIgnoreCase(String q, Pageable pageable);
}
