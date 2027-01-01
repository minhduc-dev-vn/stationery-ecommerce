package com.bookstore.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class CategoryRepositoryTest {

  @Autowired private CategoryRepository categoryRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private ProductRepository productRepository;

  private Category cat1;

  @BeforeEach
  void setUp() {
    cat1 =
        categoryRepository.save(
            Category.builder().name("Bút viết").slug("but-viet").status(1).build());

    categoryRepository.save(
        Category.builder().name("Sổ tay và giấy").slug("so-tay-va-giay").status(0).build());
  }

  @Test
  void findByName_shouldReturnCategory() {
    Optional<Category> found = categoryRepository.findByName("Bút viết");

    assertThat(found).isPresent();
    assertThat(found.get().getSlug()).isEqualTo("but-viet");
  }

  @Test
  void findByName_shouldReturnEmpty_whenNotExists() {
    Optional<Category> found = categoryRepository.findByName("Unknown");

    assertThat(found).isNotPresent();
  }

  @Test
  void findByNameContainingIgnoreCase_shouldReturnPagedResults() {
    Page<Category> page =
        categoryRepository.findByNameContainingIgnoreCase("bút", PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(1);
    assertThat(page.getContent().get(0).getName()).isEqualTo("Bút viết");
  }

  @Test
  void findByStatus_shouldReturnCorrectCategories() {
    Page<Category> page = categoryRepository.findByStatus(1, PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(1);
    assertThat(page.getContent().get(0).getSlug()).isEqualTo("but-viet");
  }

  @Test
  void findByNameContainingIgnoreCaseAndStatus_shouldReturnFilteredResults() {
    Page<Category> page =
        categoryRepository.findByNameContainingIgnoreCaseAndStatus(
            "giấy", 0, PageRequest.of(0, 10));

    assertThat(page.getTotalElements()).isEqualTo(1);
    assertThat(page.getContent().get(0).getName()).isEqualTo("Sổ tay và giấy");
  }

  @Test
  void findActiveCategoriesWithActiveProducts_shouldReturnOnlyActiveOnes() {
    Brand brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    productRepository.save(
        Product.builder()
            .name("Bút gel xanh 0,5 mm")
            .slug("but-gel-xanh-0-5-mm")
            .saleUnit("cây")
            .specification("1 bút bấm, mực xanh")
            .description("desc")
            .price(10000L)
            .discount(0L)
            .stock(10)
            .status(1)
            .category(cat1)
            .brand(brand)
            .build());

    List<Category> list = categoryRepository.findActiveCategoriesWithActiveProducts();

    assertThat(list).hasSize(1);
    assertThat(list.get(0).getName()).isEqualTo("Bút viết");
  }
}
