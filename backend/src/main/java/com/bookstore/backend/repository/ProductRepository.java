package com.bookstore.backend.repository;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT p FROM Product p WHERE p.id = :id")
  Optional<Product> findByIdForUpdate(@Param("id") String id);

  boolean existsByBrand(Brand brand);

  boolean existsByCategory(Category category);

  Optional<Product> findByName(String name);

  Optional<Product> findBySlug(String slug);

  Optional<Product> findBySlugAndStatus(String slug, int status);

  List<Product> findByCategoryAndStatus(Category category, Integer status);

  Page<Product> findByStatus(Integer status, Pageable pageable);

  @Query(
      """
      SELECT p FROM Product p
      WHERE (:status IS NULL OR p.status = :status)
        AND (
          LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.specification) LIKE LOWER(CONCAT('%', :q, '%'))
        )
      """)
  Page<Product> searchAdmin(
      @Param("q") String q, @Param("status") Integer status, Pageable pageable);

  @Query(
      """
      SELECT p FROM Product p
      WHERE (:status IS NULL OR p.status = :status)
        AND (:categoryId IS NULL OR :categoryId = '' OR p.category.id = :categoryId)
        AND (:brandId IS NULL OR :brandId = '' OR p.brand.id = :brandId)
        AND (
          :stockStatus IS NULL OR :stockStatus = ''
          OR (:stockStatus = 'in_stock' AND p.stock > 0)
          OR (:stockStatus = 'out_of_stock' AND p.stock = 0)
        )
        AND (
          :q IS NULL OR :q = ''
          OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.specification) LIKE LOWER(CONCAT('%', :q, '%'))
        )
      """)
  Page<Product> findAdminProducts(
      @Param("q") String q,
      @Param("status") Integer status,
      @Param("categoryId") String categoryId,
      @Param("brandId") String brandId,
      @Param("stockStatus") String stockStatus,
      Pageable pageable);

  @Query(
      """
      SELECT p FROM Product p
      WHERE p.status = :status
        AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
        AND (:discountedOnly = false OR p.discount > 0)
        AND (:min IS NULL OR (p.price - p.discount) >= :min)
        AND (:max IS NULL OR (p.price - p.discount) <= :max)
        AND (
          :q IS NULL OR :q = ''
          OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.specification) LIKE LOWER(CONCAT('%', :q, '%'))
        )
      """)
  Page<Product> findCatalog(
      @Param("categorySlug") String categorySlug,
      @Param("discountedOnly") boolean discountedOnly,
      @Param("q") String q,
      @Param("status") int status,
      @Param("min") Long min,
      @Param("max") Long max,
      Pageable pageable);

  @Query(
      """
      SELECT p FROM Product p
      WHERE p.status = :status
        AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
        AND (:discountedOnly = false OR p.discount > 0)
        AND (:min IS NULL OR (p.price - p.discount) >= :min)
        AND (:max IS NULL OR (p.price - p.discount) <= :max)
        AND (
          :q IS NULL OR :q = ''
          OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.specification) LIKE LOWER(CONCAT('%', :q, '%'))
        )
      ORDER BY (p.price - p.discount) ASC, p.createdAt DESC
      """)
  Page<Product> findCatalogOrderByEffectivePriceAsc(
      @Param("categorySlug") String categorySlug,
      @Param("discountedOnly") boolean discountedOnly,
      @Param("q") String q,
      @Param("status") int status,
      @Param("min") Long min,
      @Param("max") Long max,
      Pageable pageable);

  @Query(
      """
      SELECT p FROM Product p
      WHERE p.status = :status
        AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
        AND (:discountedOnly = false OR p.discount > 0)
        AND (:min IS NULL OR (p.price - p.discount) >= :min)
        AND (:max IS NULL OR (p.price - p.discount) <= :max)
        AND (
          :q IS NULL OR :q = ''
          OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(p.specification) LIKE LOWER(CONCAT('%', :q, '%'))
        )
      ORDER BY (p.price - p.discount) DESC, p.createdAt DESC
      """)
  Page<Product> findCatalogOrderByEffectivePriceDesc(
      @Param("categorySlug") String categorySlug,
      @Param("discountedOnly") boolean discountedOnly,
      @Param("q") String q,
      @Param("status") int status,
      @Param("min") Long min,
      @Param("max") Long max,
      Pageable pageable);

  @Query(
      value =
          """
          SELECT p FROM Product p
          LEFT JOIN OrderDetail od ON od.product = p
          LEFT JOIN od.order o
          WHERE p.status = :status
            AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
            AND (:discountedOnly = false OR p.discount > 0)
            AND (:min IS NULL OR (p.price - p.discount) >= :min)
            AND (:max IS NULL OR (p.price - p.discount) <= :max)
            AND (
              :q IS NULL OR :q = ''
              OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(p.specification) LIKE LOWER(CONCAT('%', :q, '%'))
            )
          GROUP BY p
          ORDER BY SUM(CASE WHEN o.status = 3 THEN od.quantity ELSE 0 END) DESC, p.createdAt DESC
          """,
      countQuery =
          """
          SELECT COUNT(DISTINCT p.id) FROM Product p
          WHERE p.status = :status
            AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
            AND (:discountedOnly = false OR p.discount > 0)
            AND (:min IS NULL OR (p.price - p.discount) >= :min)
            AND (:max IS NULL OR (p.price - p.discount) <= :max)
            AND (
              :q IS NULL OR :q = ''
              OR LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(p.specification) LIKE LOWER(CONCAT('%', :q, '%'))
            )
          """)
  Page<Product> findCatalogOrderByTotalSold(
      @Param("categorySlug") String categorySlug,
      @Param("discountedOnly") boolean discountedOnly,
      @Param("q") String q,
      @Param("status") int status,
      @Param("min") Long min,
      @Param("max") Long max,
      Pageable pageable);

  @Query(
      value =
          """
          SELECT p
          FROM Product p
          JOIN OrderDetail od ON od.product = p
          JOIN od.order o
          WHERE p.status IN :statuses
            AND o.status = 3
          GROUP BY p
          ORDER BY SUM(od.quantity) DESC
          """,
      countQuery =
          """
          SELECT COUNT(DISTINCT p.id)
          FROM Product p
          JOIN OrderDetail od ON od.product = p
          JOIN od.order o
          WHERE p.status IN :statuses
            AND o.status = 3
          """)
  Page<Product> findByStatusInOrderByTotalSold(
      @Param("statuses") List<Integer> statuses, Pageable pageable);
}
