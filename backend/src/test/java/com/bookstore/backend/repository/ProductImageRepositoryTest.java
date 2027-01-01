package com.bookstore.backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class ProductImageRepositoryTest {

  @Autowired private ProductImageRepository productImageRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private BrandRepository brandRepository;
  @Autowired private CategoryRepository categoryRepository;

  private Product product;

  @BeforeEach
  void setup() {
    Category category =
        categoryRepository.save(
            Category.builder().name("Bút viết").slug("but-viet").status(1).build());

    Brand brand = brandRepository.save(Brand.builder().name("Nét Mực").slug("net-muc").build());

    product =
        productRepository.save(
            Product.builder()
                .name("Bút gel xanh 0,5 mm")
                .slug("but-gel-xanh-0-5-mm")
                .saleUnit("cây")
                .specification("1 bút bấm, mực xanh")
                .description("Bút gel mực đều")
                .price(10000L)
                .discount(1000L)
                .stock(80)
                .status(1)
                .category(category)
                .brand(brand)
                .build());
  }

  @Test
  void existsByProduct_shouldReturnTrue_whenImagesExist() {
    productImageRepository.save(
        ProductImage.builder().product(product).image("/uploads/products/p1/img1.webp").build());

    assertThat(productImageRepository.existsByProduct(product)).isTrue();
  }

  @Test
  void existsByProduct_shouldReturnFalse_whenNoImages() {
    assertThat(productImageRepository.existsByProduct(product)).isFalse();
  }

  @Test
  void countByProduct_shouldReturnExactCount() {
    productImageRepository.save(ProductImage.builder().product(product).image("a.webp").build());
    productImageRepository.save(ProductImage.builder().product(product).image("b.webp").build());

    assertThat(productImageRepository.countByProduct(product)).isEqualTo(2L);
  }

  @Test
  void findByProduct_shouldReturnAllImagesOfProduct() {
    productImageRepository.save(ProductImage.builder().product(product).image("a.webp").build());
    productImageRepository.save(ProductImage.builder().product(product).image("b.webp").build());

    List<ProductImage> list = productImageRepository.findByProduct(product);

    assertThat(list).hasSize(2);
    assertThat(list).extracting("image").containsExactlyInAnyOrder("a.webp", "b.webp");
  }

  @Test
  void findByProduct_shouldReturnEmpty_whenProductHasNoImages() {
    assertThat(productImageRepository.findByProduct(product)).isEmpty();
  }

  @Test
  void deleteByProduct_shouldRemoveAllImagesOfProduct() {
    productImageRepository.save(ProductImage.builder().product(product).image("a.webp").build());
    productImageRepository.save(ProductImage.builder().product(product).image("b.webp").build());

    productImageRepository.deleteByProduct(product);

    assertThat(productImageRepository.findByProduct(product)).isEmpty();
  }
}
