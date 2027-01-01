package com.bookstore.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.backend.entities.Brand;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class BrandRepositoryTest {

  @Autowired private BrandRepository brandRepository;

  @BeforeEach
  void setup() {
    brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());
    brandRepository.save(Brand.builder().name("Nếp Giấy").slug("nep-giay").build());
  }

  @Test
  void findByName_shouldReturnBrand() {
    Optional<Brand> result = brandRepository.findByName("Nét Mực");

    assertThat(result).isPresent();
    assertThat(result.get().getSlug()).isEqualTo("net-muc");
  }

  @Test
  void findByName_shouldReturnEmpty_whenNotFound() {
    Optional<Brand> result = brandRepository.findByName("Không tồn tại");

    assertThat(result).isNotPresent();
  }

  @Test
  void findBySlug_shouldReturnBrand() {
    Optional<Brand> result = brandRepository.findBySlug("nep-giay");

    assertThat(result).isPresent();
    assertThat(result.get().getName()).isEqualTo("Nếp Giấy");
  }

  @Test
  void findByNameContainingIgnoreCase_shouldReturnMatchingBrands() {
    var result = brandRepository.findByNameContainingIgnoreCase("mực", PageRequest.of(0, 10));

    assertThat(result.getTotalElements()).isEqualTo(1);
    assertThat(result.getContent().get(0).getName()).isEqualTo("Nét Mực");
  }

  @Test
  void findByNameContainingIgnoreCase_shouldReturnAllMatching() {
    var result = brandRepository.findByNameContainingIgnoreCase("giấy", PageRequest.of(0, 10));

    assertThat(result.getTotalElements()).isEqualTo(1);
    assertThat(result.getContent().get(0).getName()).isEqualTo("Nếp Giấy");
  }

  @Test
  void findByNameContainingIgnoreCase_shouldReturnEmpty_whenNoMatch() {
    var result = brandRepository.findByNameContainingIgnoreCase("abc", PageRequest.of(0, 10));

    assertThat(result.getTotalElements()).isZero();
  }
}
