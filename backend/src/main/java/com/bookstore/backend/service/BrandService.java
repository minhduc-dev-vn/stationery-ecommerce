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

@Service
public class BrandService {

  private final BrandRepository brandRepository;
  private final ProductRepository productRepository;

  public BrandService(BrandRepository brandRepository, ProductRepository productRepository) {
    this.brandRepository = brandRepository;
    this.productRepository = productRepository;
  }

  public Page<Brand> getAllBrands(int page, int limit, String q) {
    Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("createdAt").descending());
    if (q != null && !q.isBlank()) {
      return brandRepository.findByNameContainingIgnoreCase(q.trim(), pageable);
    }
    return brandRepository.findAll(pageable);
  }

  public List<Brand> getAllBrands1() {
    return brandRepository.findAll(Sort.by("createdAt").descending());
  }

  public Optional<Brand> getBrandById(String id) {
    return brandRepository.findById(id);
  }

  public Brand createBrand(Brand brand) {
    if (brand == null || brand.getName() == null || brand.getName().isBlank()) {
      throw new IllegalArgumentException("Tên thương hiệu không được để trống");
    }

    String normalizedName = brand.getName().trim();
    String slug = SlugUtil.toSlug(normalizedName);

    if (brandRepository.findByName(normalizedName).isPresent()
        || brandRepository.findBySlug(slug).isPresent()) {
      throw new IllegalArgumentException("Tên thương hiệu đã tồn tại");
    }

    brand.setName(normalizedName);
    brand.setSlug(slug);
    return brandRepository.save(brand);
  }

  public Brand updateBrand(String id, Brand brand) {
    if (brand == null || brand.getName() == null || brand.getName().isBlank()) {
      throw new IllegalArgumentException("Tên thương hiệu không được để trống");
    }

    String normalizedName = brand.getName().trim();
    String slug = SlugUtil.toSlug(normalizedName);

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
