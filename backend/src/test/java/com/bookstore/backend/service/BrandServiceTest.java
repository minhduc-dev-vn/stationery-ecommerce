package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.repository.BrandRepository;
import com.bookstore.backend.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class BrandServiceTest {

  @Mock private BrandRepository brandRepository;
  @Mock private ProductRepository productRepository;

  @InjectMocks private BrandService brandService;

  private Brand brand;

  @BeforeEach
  void setup() {
    brand = Brand.builder().id("br1").name("Nét Mực").slug("net-muc").build();
  }

  @Test
  void testGetAllBrands_WithQuery() {
    Page<Brand> page = new PageImpl<>(List.of(brand));
    when(brandRepository.findByNameContainingIgnoreCase(eq("mực"), any(Pageable.class)))
        .thenReturn(page);

    Page<Brand> result = brandService.getAllBrands(1, 10, "mực");

    assertEquals(1, result.getTotalElements());
    verify(brandRepository).findByNameContainingIgnoreCase(eq("mực"), any(Pageable.class));
  }

  @Test
  void testGetAllBrands_NoQuery() {
    Page<Brand> page = new PageImpl<>(List.of(brand));
    when(brandRepository.findAll(any(Pageable.class))).thenReturn(page);

    Page<Brand> result = brandService.getAllBrands(1, 10, null);

    assertEquals(1, result.getTotalElements());
    verify(brandRepository).findAll(any(Pageable.class));
  }

  @Test
  void testGetAllBrands1() {
    when(brandRepository.findAll(any(Sort.class))).thenReturn(List.of(brand));

    List<Brand> list = brandService.getAllBrands1();

    assertEquals(1, list.size());
  }

  @Test
  void testGetBrandById() {
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));

    Optional<Brand> result = brandService.getBrandById("br1");

    assertTrue(result.isPresent());
    assertEquals("br1", result.get().getId());
  }

  @Test
  void testCreateBrand_Success() {
    Brand newBrand = Brand.builder().name("Bàn Gọn").build();

    when(brandRepository.findByName("Bàn Gọn")).thenReturn(Optional.empty());
    when(brandRepository.findBySlug("ban-gon")).thenReturn(Optional.empty());
    when(brandRepository.save(any()))
        .thenAnswer(
            inv -> {
              Brand b = inv.getArgument(0);
              b.setId("br123");
              return b;
            });

    Brand result = brandService.createBrand(newBrand);

    assertNotNull(result.getId());
    assertEquals("br123", result.getId());
    assertEquals("ban-gon", result.getSlug());
    verify(brandRepository).save(any(Brand.class));
  }

  @Test
  void testCreateBrand_NameExists() {
    when(brandRepository.findByName("Nét Mực")).thenReturn(Optional.of(brand));

    Brand newBrand = Brand.builder().name("Nét Mực").build();

    assertThrows(IllegalArgumentException.class, () -> brandService.createBrand(newBrand));
  }

  @Test
  void testUpdateBrand_Success() {
    Brand updateData = Brand.builder().name("Nếp Giấy").build();

    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(brandRepository.findByName("Nếp Giấy")).thenReturn(Optional.empty());
    when(brandRepository.findBySlug("nep-giay")).thenReturn(Optional.empty());
    when(brandRepository.save(any())).thenReturn(brand);

    Brand result = brandService.updateBrand("br1", updateData);

    assertEquals("Nếp Giấy", result.getName());
    verify(brandRepository).save(any(Brand.class));
  }

  @Test
  void testUpdateBrand_NameExists() {
    Brand conflict = Brand.builder().id("br999").name("Nếp Giấy").build();
    Brand updateData = Brand.builder().name("Nếp Giấy").build();

    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(brandRepository.findByName("Nếp Giấy")).thenReturn(Optional.of(conflict));

    assertThrows(IllegalArgumentException.class, () -> brandService.updateBrand("br1", updateData));
  }

  @Test
  void testUpdateBrand_NotFound() {
    when(brandRepository.findById("br1")).thenReturn(Optional.empty());

    Brand updateData = Brand.builder().name("Nếp Giấy").build();

    assertThrows(EntityNotFoundException.class, () -> brandService.updateBrand("br1", updateData));
  }

  @Test
  void testDeleteBrand_Success() {
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.existsByBrand(brand)).thenReturn(false);

    assertDoesNotThrow(() -> brandService.deleteBrand("br1"));
    verify(brandRepository).deleteById("br1");
  }

  @Test
  void testDeleteBrand_NotFound() {
    when(brandRepository.findById("br1")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> brandService.deleteBrand("br1"));
  }

  @Test
  void testDeleteBrand_HasProducts() {
    when(brandRepository.findById("br1")).thenReturn(Optional.of(brand));
    when(productRepository.existsByBrand(brand)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> brandService.deleteBrand("br1"));
  }

  @Test
  void testCreateBrand_WhitespaceOnly_Throws() {
    Brand blank = Brand.builder().name("   ").build();
    assertThrows(IllegalArgumentException.class, () -> brandService.createBrand(blank));
  }

  @Test
  void testCreateBrand_NameExceeds50Chars_Throws() {
    Brand tooLong = Brand.builder().name("B".repeat(51)).build();
    assertThrows(IllegalArgumentException.class, () -> brandService.createBrand(tooLong));
  }

  @Test
  void testCreateBrand_SymbolOnlyProducesEmptySlug_Throws() {
    Brand symbols = Brand.builder().name("@@@ ###").build();
    assertThrows(IllegalArgumentException.class, () -> brandService.createBrand(symbols));
  }

  @Test
  void testCreateBrand_NormalizesSpacesAndDetectsDuplicateSlug() {
    Brand dup = Brand.builder().name("  nét   MỰC ").build();
    when(brandRepository.findByName("nét MỰC")).thenReturn(Optional.empty());
    when(brandRepository.findBySlug("net-muc")).thenReturn(Optional.of(brand));

    assertThrows(IllegalArgumentException.class, () -> brandService.createBrand(dup));
  }

  @Test
  void testUpdateBrand_NameExceeds50Chars_Throws() {
    Brand tooLong = Brand.builder().name("T".repeat(51)).build();
    assertThrows(IllegalArgumentException.class, () -> brandService.updateBrand("br1", tooLong));
  }
}
