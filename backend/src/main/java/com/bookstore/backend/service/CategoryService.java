package com.bookstore.backend.service;

import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.repository.CategoryRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.utils.SlugUtil;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

  private static final int MAX_NAME_LENGTH = 50;
  private static final int MAX_SLUG_LENGTH = 50;
  private static final int MAX_LIMIT = 100;

  private final CategoryRepository categoryRepository;
  private final ProductRepository productRepository;

  public CategoryService(
      CategoryRepository categoryRepository, ProductRepository productRepository) {
    this.categoryRepository = categoryRepository;
    this.productRepository = productRepository;
  }

  private Pageable buildPageable(int page, int limit) {
    int safePage = Math.max(1, page);
    int safeLimit = Math.max(1, Math.min(limit, MAX_LIMIT));
    return PageRequest.of(safePage - 1, safeLimit, Sort.by("createdAt").descending());
  }

  private void validateStatus(Integer status) {
    if (status == null || (status != 0 && status != 1)) {
      throw new IllegalArgumentException("Trạng thái danh mục không hợp lệ");
    }
  }

  private String normalizeAndValidateName(String rawName) {
    if (rawName == null) {
      throw new IllegalArgumentException("Tên danh mục không được để trống");
    }
    String normalized = rawName.trim().replaceAll("\\s+", " ");
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException("Tên danh mục không được để trống");
    }
    if (normalized.length() > MAX_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "Tên danh mục không được vượt quá " + MAX_NAME_LENGTH + " ký tự");
    }
    return normalized;
  }

  private String generateAndValidateSlug(String normalizedName) {
    String slug = SlugUtil.toSlug(normalizedName);
    if (slug == null || slug.isBlank()) {
      throw new IllegalArgumentException("Tên danh mục phải chứa ít nhất một chữ cái hoặc chữ số");
    }
    if (slug.length() > MAX_SLUG_LENGTH) {
      throw new IllegalArgumentException(
          "Tên danh mục tạo đường dẫn vượt quá " + MAX_SLUG_LENGTH + " ký tự");
    }
    return slug;
  }

  public Page<Category> getAllCategories(int page, int limit, String q, Integer status) {
    if (status != null) {
      validateStatus(status);
    }
    Pageable pageable = buildPageable(page, limit);
    String normalizedQuery = q != null ? q.trim() : null;
    if (normalizedQuery != null && !normalizedQuery.isEmpty() && status != null) {
      return categoryRepository.findByNameContainingIgnoreCaseAndStatus(
          normalizedQuery, status, pageable);
    } else if (normalizedQuery != null && !normalizedQuery.isEmpty()) {
      return categoryRepository.findByNameContainingIgnoreCase(normalizedQuery, pageable);
    } else if (status != null) {
      return categoryRepository.findByStatus(status, pageable);
    }
    return categoryRepository.findAll(pageable);
  }

  public List<Category> getAllCategories1() {
    return categoryRepository.findAll(Sort.by("createdAt").descending());
  }

  // Lấy các danh mục đang hiển thị và có ít nhất 1 sản phẩm đang bán
  public List<Category> getActiveCategoriesWithActiveProducts() {
    return categoryRepository.findActiveCategoriesWithActiveProducts();
  }

  public Optional<Category> getCategoryById(String id) {
    return categoryRepository.findById(id);
  }

  @Transactional
  public Category createCategory(Category category) {
    if (category == null) {
      throw new IllegalArgumentException("Tên danh mục không được để trống");
    }

    String normalizedName = normalizeAndValidateName(category.getName());
    String slug = generateAndValidateSlug(normalizedName);

    if (categoryRepository.findByName(normalizedName).isPresent()
        || categoryRepository.findBySlug(slug).isPresent()) {
      throw new IllegalArgumentException("Tên danh mục đã tồn tại");
    }

    Integer status = category.getStatus() != null ? category.getStatus() : 1;
    validateStatus(status);

    category.setName(normalizedName);
    category.setSlug(slug);
    category.setStatus(status);
    return categoryRepository.save(category);
  }

  @Transactional
  public Category updateCategory(String id, Category category) {
    if (category == null) {
      throw new IllegalArgumentException("Tên danh mục không được để trống");
    }

    String normalizedName = normalizeAndValidateName(category.getName());
    Integer status = category.getStatus();
    validateStatus(status);
    String slug = generateAndValidateSlug(normalizedName);

    return categoryRepository
        .findById(id)
        .map(
            existingCategory -> {
              categoryRepository
                  .findByName(normalizedName)
                  .filter(c -> !c.getId().equals(id))
                  .ifPresent(
                      c -> {
                        throw new IllegalArgumentException("Tên danh mục đã tồn tại");
                      });

              categoryRepository
                  .findBySlug(slug)
                  .filter(c -> !c.getId().equals(id))
                  .ifPresent(
                      c -> {
                        throw new IllegalArgumentException("Tên danh mục đã tồn tại");
                      });

              existingCategory.setName(normalizedName);
              existingCategory.setSlug(slug);
              existingCategory.setStatus(status);

              // Quy tắc T02/T03.5: khi ẩn danh mục thì ẩn các sản phẩm đang bán thuộc danh mục;
              // khi hiện lại danh mục không tự động bật lại các sản phẩm đã ẩn trước đó.
              if (existingCategory.getStatus() == 0) {
                List<Product> products =
                    productRepository.findByCategoryAndStatus(existingCategory, 1);
                products.forEach(product -> product.setStatus(0));
                productRepository.saveAll(products);
              }

              return categoryRepository.save(existingCategory);
            })
        .orElse(null);
  }

  @Transactional
  public Category updateCategoryStatus(String id, Integer status) {
    validateStatus(status);

    return categoryRepository
        .findById(id)
        .map(
            category -> {
              category.setStatus(status);

              // Quy tắc T02/T03.5: khi ẩn danh mục thì ẩn các sản phẩm đang bán thuộc danh mục;
              // khi hiện lại danh mục không tự động bật lại các sản phẩm đã ẩn trước đó.
              if (status == 0) {
                List<Product> products = productRepository.findByCategoryAndStatus(category, 1);
                products.forEach(product -> product.setStatus(0));
                productRepository.saveAll(products);
              }

              return categoryRepository.save(category);
            })
        .orElseThrow(() -> new EntityNotFoundException("Danh mục không tìm thấy"));
  }

  @Transactional
  public void deleteCategory(String id) {
    Category category =
        categoryRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Danh mục không tìm thấy"));

    if (productRepository.existsByCategory(category)) {
      throw new IllegalStateException(
          "Danh mục này không thể xóa vì vẫn còn sản phẩm liên kết với nó");
    }

    categoryRepository.deleteById(id);
  }
}
