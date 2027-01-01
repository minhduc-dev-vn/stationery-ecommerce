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

  private final CategoryRepository categoryRepository;
  private final ProductRepository productRepository;

  public CategoryService(
      CategoryRepository categoryRepository, ProductRepository productRepository) {
    this.categoryRepository = categoryRepository;
    this.productRepository = productRepository;
  }

  public Page<Category> getAllCategories(int page, int limit, String q, Integer status) {
    Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("createdAt").descending());
    if (q != null && !q.isBlank() && status != null) {
      return categoryRepository.findByNameContainingIgnoreCaseAndStatus(q.trim(), status, pageable);
    } else if (q != null && !q.isBlank()) {
      return categoryRepository.findByNameContainingIgnoreCase(q.trim(), pageable);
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

  public Category createCategory(Category category) {
    if (category == null || category.getName() == null || category.getName().isBlank()) {
      throw new IllegalArgumentException("Tên danh mục không được để trống");
    }

    String normalizedName = category.getName().trim();
    String slug = SlugUtil.toSlug(normalizedName);

    if (categoryRepository.findByName(normalizedName).isPresent()
        || categoryRepository.findBySlug(slug).isPresent()) {
      throw new IllegalArgumentException("Tên danh mục đã tồn tại");
    }

    Integer status = category.getStatus() != null ? category.getStatus() : 1;
    if (status != 0 && status != 1) {
      throw new IllegalArgumentException("Trạng thái danh mục không hợp lệ");
    }

    category.setName(normalizedName);
    category.setSlug(slug);
    category.setStatus(status);
    return categoryRepository.save(category);
  }

  @Transactional
  public Category updateCategory(String id, Category category) {
    if (category == null || category.getName() == null || category.getName().isBlank()) {
      throw new IllegalArgumentException("Tên danh mục không được để trống");
    }

    Integer status = category.getStatus();
    if (status == null || (status != 0 && status != 1)) {
      throw new IllegalArgumentException("Trạng thái danh mục không hợp lệ");
    }

    String normalizedName = category.getName().trim();
    String slug = SlugUtil.toSlug(normalizedName);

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

              // Nếu danh mục bị ẩn, ẩn tất cả sản phẩm thuộc danh mục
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
    if (status == null || (status != 0 && status != 1)) {
      throw new IllegalArgumentException("Trạng thái danh mục không hợp lệ");
    }

    return categoryRepository
        .findById(id)
        .map(
            category -> {
              category.setStatus(status);

              // Nếu danh mục bị ẩn, ẩn tất cả sản phẩm thuộc danh mục
              if (status == 0) {
                List<Product> products = productRepository.findByCategoryAndStatus(category, 1);
                products.forEach(product -> product.setStatus(0));
                productRepository.saveAll(products);
              }

              return categoryRepository.save(category);
            })
        .orElseThrow(() -> new EntityNotFoundException("Danh mục không tìm thấy"));
  }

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
