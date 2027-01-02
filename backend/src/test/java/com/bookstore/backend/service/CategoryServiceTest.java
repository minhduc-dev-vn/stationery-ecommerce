package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.entities.Category;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.repository.CategoryRepository;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class CategoryServiceTest {

  @Mock private CategoryRepository categoryRepository;
  @Mock private ProductRepository productRepository;

  @InjectMocks private CategoryService categoryService;

  private Category category;

  @BeforeEach
  void setup() {
    category = Category.builder().id("c1").name("Bút viết").slug("but-viet").status(1).build();
  }

  @Test
  void testGetAllCategories_WithQAndStatus() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
    Page<Category> page = new PageImpl<>(List.of(category));

    when(categoryRepository.findByNameContainingIgnoreCaseAndStatus("bút", 1, pageable))
        .thenReturn(page);

    Page<Category> result = categoryService.getAllCategories(1, 10, "bút", 1);

    assertEquals(1, result.getContent().size());
  }

  @Test
  void testGetAllCategories_WithQOnly() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
    when(categoryRepository.findByNameContainingIgnoreCase("bút", pageable))
        .thenReturn(new PageImpl<>(List.of(category)));

    Page<Category> result = categoryService.getAllCategories(1, 10, "bút", null);
    assertEquals(1, result.getContent().size());
  }

  @Test
  void testGetAllCategories_WithStatusOnly() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
    when(categoryRepository.findByStatus(1, pageable))
        .thenReturn(new PageImpl<>(List.of(category)));

    Page<Category> result = categoryService.getAllCategories(1, 10, null, 1);
    assertEquals(1, result.getContent().size());
  }

  @Test
  void testGetAllCategories_NoFilter() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
    when(categoryRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(category)));

    Page<Category> result = categoryService.getAllCategories(1, 10, null, null);
    assertEquals(1, result.getContent().size());
  }

  @Test
  void testCreateCategory_Success() {
    when(categoryRepository.findByName("Bút viết")).thenReturn(Optional.empty());
    when(categoryRepository.findBySlug("but-viet")).thenReturn(Optional.empty());
    when(categoryRepository.save(any())).thenReturn(category);

    Category result = categoryService.createCategory(category);
    assertEquals("Bút viết", result.getName());
  }

  @Test
  void testCreateCategory_DuplicateName() {
    when(categoryRepository.findByName("Bút viết")).thenReturn(Optional.of(category));

    assertThrows(IllegalArgumentException.class, () -> categoryService.createCategory(category));
  }

  @Test
  void testUpdateCategory_Success() {
    Category newData = Category.builder().name("Sổ tay").status(1).build();

    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(categoryRepository.findByName("Sổ tay")).thenReturn(Optional.empty());
    when(categoryRepository.findBySlug("so-tay")).thenReturn(Optional.empty());
    when(categoryRepository.save(any())).thenReturn(category);

    Category updated = categoryService.updateCategory("c1", newData);
    assertEquals("Sổ tay", updated.getName());
  }

  @Test
  void testUpdateCategory_NotFound() {
    when(categoryRepository.findById("c1")).thenReturn(Optional.empty());
    assertNull(categoryService.updateCategory("c1", category));
  }

  @Test
  void testUpdateCategory_DuplicateName() {
    Category duplicate = Category.builder().id("c2").name("Dup").build();
    Category updateData = Category.builder().name("Dup").status(1).build();

    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(categoryRepository.findByName("Dup")).thenReturn(Optional.of(duplicate));

    assertThrows(
        IllegalArgumentException.class, () -> categoryService.updateCategory("c1", updateData));
  }

  @Test
  void testUpdateCategory_HiddenCategory_HidesProducts() {
    category.setStatus(1);
    Category update = Category.builder().name("Hidden Cat").status(0).build();

    Product p1 = Product.builder().id("p1").status(1).build();
    Product p2 = Product.builder().id("p2").status(1).build();

    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(categoryRepository.findByName("Hidden Cat")).thenReturn(Optional.empty());
    when(categoryRepository.findBySlug("hidden-cat")).thenReturn(Optional.empty());
    when(productRepository.findByCategoryAndStatus(category, 1)).thenReturn(List.of(p1, p2));
    when(categoryRepository.save(any())).thenReturn(category);

    categoryService.updateCategory("c1", update);

    assertEquals(0, p1.getStatus());
    assertEquals(0, p2.getStatus());
  }

  @Test
  void testUpdateCategoryStatus_Success() {
    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(categoryRepository.save(any())).thenReturn(category);

    Category result = categoryService.updateCategoryStatus("c1", 1);
    assertEquals(1, result.getStatus());
  }

  @Test
  void testUpdateCategoryStatus_HideProducts() {
    Product p = Product.builder().status(1).build();

    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(productRepository.findByCategoryAndStatus(category, 1)).thenReturn(List.of(p));
    when(categoryRepository.save(any())).thenReturn(category);

    categoryService.updateCategoryStatus("c1", 0);

    assertEquals(0, p.getStatus());
  }

  @Test
  void testUpdateCategoryStatus_NotFound() {
    when(categoryRepository.findById("c1")).thenReturn(Optional.empty());
    assertThrows(
        EntityNotFoundException.class, () -> categoryService.updateCategoryStatus("c1", 1));
  }

  @Test
  void testDeleteCategory_Success() {
    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(productRepository.existsByCategory(category)).thenReturn(false);

    assertDoesNotThrow(() -> categoryService.deleteCategory("c1"));
    verify(categoryRepository).deleteById("c1");
  }

  @Test
  void testDeleteCategory_NotFound() {
    when(categoryRepository.findById("c1")).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> categoryService.deleteCategory("c1"));
  }

  @Test
  void testDeleteCategory_HasProducts() {
    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(productRepository.existsByCategory(category)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> categoryService.deleteCategory("c1"));
  }

  @Test
  void testCreateCategory_WhitespaceOnly_Throws() {
    Category blank = Category.builder().name("    ").status(1).build();
    assertThrows(IllegalArgumentException.class, () -> categoryService.createCategory(blank));
  }

  @Test
  void testCreateCategory_NameExceeds50Chars_Throws() {
    Category tooLong = Category.builder().name("A".repeat(51)).status(1).build();
    assertThrows(IllegalArgumentException.class, () -> categoryService.createCategory(tooLong));
  }

  @Test
  void testCreateCategory_SymbolOnlyProducesEmptySlug_Throws() {
    Category symbols = Category.builder().name("!!! --- ???").status(1).build();
    assertThrows(IllegalArgumentException.class, () -> categoryService.createCategory(symbols));
  }

  @Test
  void testCreateCategory_NormalizesMultipleSpacesAndDetectsDuplicateSlug() {
    Category normalizedDup = Category.builder().name("  bút    VIẾT  ").status(1).build();
    when(categoryRepository.findByName("bút VIẾT")).thenReturn(Optional.empty());
    when(categoryRepository.findBySlug("but-viet")).thenReturn(Optional.of(category));

    assertThrows(
        IllegalArgumentException.class, () -> categoryService.createCategory(normalizedDup));
  }

  @Test
  void testUpdateCategoryStatus_ShowCategory_DoesNotModifyProducts() {
    category.setStatus(0);
    when(categoryRepository.findById("c1")).thenReturn(Optional.of(category));
    when(categoryRepository.save(any())).thenReturn(category);

    Category result = categoryService.updateCategoryStatus("c1", 1);

    assertEquals(1, result.getStatus());
    verify(productRepository, never()).findByCategoryAndStatus(any(), any());
    verify(productRepository, never()).saveAll(any());
  }

  @Test
  void testGetAllCategories_InvalidStatusFilter_Throws() {
    assertThrows(
        IllegalArgumentException.class, () -> categoryService.getAllCategories(1, 10, null, 2));
  }
}
