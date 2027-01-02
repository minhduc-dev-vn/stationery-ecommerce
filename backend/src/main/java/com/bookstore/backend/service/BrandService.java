package com.bookstore.backend.service;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.repository.BrandRepository;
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
public class BrandService {

  private static final int MAX_NAME_LENGTH = 50;
  private static final int MAX_SLUG_LENGTH = 50;
  private static final int MAX_LIMIT = 100;

  private final BrandRepository brandRepository;
  private final ProductRepository productRepository;

  public BrandService(BrandRepository brandRepository, ProductRepository productRepository) {
    this.brandRepository = brandRepository;
    this.productRepository = productRepository;
  }

  private Pageable buildPageable(int page, int limit) {
    int safePage = Math.max(1, page);
    int safeLimit = Math.max(1, Math.min(limit, MAX_LIMIT));
    return PageRequest.of(safePage - 1, safeLimit, Sort.by("createdAt").descending());
  }

  private String normalizeAndValidateName(String rawName) {
    if (rawName == null) {
      throw new IllegalArgumentException("Tên thương hiệu không được để trống");
    }
    String normalized = rawName.trim().replaceAll("\\s+", " ");
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException("Tên thương hiệu không được để trống");
    }
    if (normalized.length() > MAX_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "Tên thương hiệu không được vượt quá " + MAX_NAME_LENGTH + " ký tự");
    }
    return normalized;
  }

  private String generateAndValidateSlug(String normalizedName) {
    String slug = SlugUtil.toSlug(normalizedName);
    if (slug == null || slug.isBlank()) {
      throw new IllegalArgumentException(
          "Tên thương hiệu phải chứa ít nhất một chữ cái hoặc chữ số");
    }
    if (slug.length() > MAX_SLUG_LENGTH) {
      throw new IllegalArgumentException(
          "Tên thương hiệu tạo đường dẫn vượt quá " + MAX_SLUG_LENGTH + " ký tự");
    }
    return slug;
  }

  public Page<Brand> getAllBrands(int page, int limit, String q) {
    Pageable pageable = buildPageable(page, limit);
    String normalizedQuery = q != null ? q.trim() : null;
    if (normalizedQuery != null && !normalizedQuery.isEmpty()) {
      return brandRepository.findByNameContainingIgnoreCase(normalizedQuery, pageable);
    }
    return brandRepository.findAll(pageable);
  }

  public List<Brand> getAllBrands1() {
    return brandRepository.findAll(Sort.by("createdAt").descending());
  }

  public Optional<Brand> getBrandById(String id) {
    return brandRepository.findById(id);
  }

  @Transactional
  public Brand createBrand(Brand brand) {
    if (brand == null) {
      throw new IllegalArgumentException("Tên thương hiệu không được để trống");
    }

    String normalizedName = normalizeAndValidateName(brand.getName());
    String slug = generateAndValidateSlug(normalizedName);

    if (brandRepository.findByName(normalizedName).isPresent()
        || brandRepository.findBySlug(slug).isPresent()) {
      throw new IllegalArgumentException("Tên thương hiệu đã tồn tại");
    }

    brand.setName(normalizedName);
    brand.setSlug(slug);
    return brandRepository.save(brand);
  }

  @Transactional
  public Brand updateBrand(String id, Brand brand) {
    if (brand == null) {
      throw new IllegalArgumentException("Tên thương hiệu không được để trống");
    }

    String normalizedName = normalizeAndValidateName(brand.getName());
    String slug = generateAndValidateSlug(normalizedName);

    return brandRepository
        .findById(id)
        .map(
            existingBrand -> {
              brandRepository
                  .findByName(normalizedName)
                  .filter(b -> !b.getId().equals(id))
                  .ifPresent(
                      b -> {
                        throw new IllegalArgumentException("Tên thương hiệu đã tồn tại");
                      });

              brandRepository
                  .findBySlug(slug)
                  .filter(b -> !b.getId().equals(id))
                  .ifPresent(
                      b -> {
                        throw new IllegalArgumentException("Tên thương hiệu đã tồn tại");
                      });

              existingBrand.setName(normalizedName);
              existingBrand.setSlug(slug);
              return brandRepository.save(existingBrand);
            })
        .orElseThrow(() -> new EntityNotFoundException("Thương hiệu không tìm thấy"));
  }

  @Transactional
  public void deleteBrand(String id) {
    Brand brand =
        brandRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Thương hiệu không tìm thấy"));

    if (productRepository.existsByBrand(brand)) {
      throw new IllegalStateException(
          "Thương hiệu này không thể xóa vì vẫn còn sản phẩm liên kết với nó");
    }

    brandRepository.deleteById(id);
  }
}
