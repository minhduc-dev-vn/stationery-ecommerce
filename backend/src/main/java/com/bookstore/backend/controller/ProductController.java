package com.bookstore.backend.controller;

import com.bookstore.backend.dto.ProductDTO;
import com.bookstore.backend.dto.ProductDetailDTO;
import com.bookstore.backend.dto.UpdateStockRequest;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.service.ProductService;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/product")
public class ProductController {

  private final ProductService productService;

  public ProductController(ProductService productService) {
    this.productService = productService;
  }

  @GetMapping
  public ResponseEntity<?> getAllProducts(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) Integer status,
      @RequestParam(required = false) String categoryId,
      @RequestParam(required = false) String brandId,
      @RequestParam(required = false) String stockStatus) {
    boolean hasExtendedFilters =
        (categoryId != null && !categoryId.isBlank())
            || (brandId != null && !brandId.isBlank())
            || (stockStatus != null && !stockStatus.isBlank());
    Page<ProductDTO> productPage =
        hasExtendedFilters
            ? productService.getAllProducts(
                page, limit, q, status, categoryId, brandId, stockStatus)
            : productService.getAllProducts(page, limit, q, status);

    return ResponseEntity.ok(
        Map.of(
            "products", productPage.getContent(),
            "totalPages", productPage.getTotalPages(),
            "total", productPage.getTotalElements()));
  }

  @GetMapping("/active")
  public ResponseEntity<?> getAllActiveProducts(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String sort,
      @RequestParam(required = false) Long min,
      @RequestParam(required = false) Long max) {
    Page<ProductDTO> productPage = productService.getAllActiveProducts(page, q, sort, min, max);

    return ResponseEntity.ok(
        Map.of(
            "products", productPage.getContent(),
            "totalPages", productPage.getTotalPages(),
            "total", productPage.getTotalElements()));
  }

  @GetMapping("/active/discount")
  public ResponseEntity<?> getDiscountedActiveProducts(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String sort,
      @RequestParam(required = false) Long min,
      @RequestParam(required = false) Long max) {
    Page<ProductDTO> productPage =
        productService.getDiscountedActiveProducts(page, q, sort, min, max);

    return ResponseEntity.ok(
        Map.of(
            "products", productPage.getContent(),
            "totalPages", productPage.getTotalPages(),
            "total", productPage.getTotalElements()));
  }

  @GetMapping("/active/category/{slug}")
  public ResponseEntity<?> getActiveProductsByCategory(
      @PathVariable("slug") String slug,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String sort,
      @RequestParam(required = false) Long min,
      @RequestParam(required = false) Long max) {
    Page<ProductDTO> productPage =
        productService.getActiveProductsByCategory(slug, page, q, sort, min, max);

    return ResponseEntity.ok(
        Map.of(
            "products", productPage.getContent(),
            "totalPages", productPage.getTotalPages(),
            "total", productPage.getTotalElements()));
  }

  @GetMapping("/bestseller")
  public ResponseEntity<?> getAllProductsByTotalSold() {
    List<ProductDTO> bestsellerProducts = productService.getAllProductsByTotalSold();
    return ResponseEntity.ok(Map.of("products", bestsellerProducts));
  }

  @GetMapping("/active/bestseller")
  public ResponseEntity<?> getActiveProductsByTotalSold() {
    List<ProductDTO> bestsellerProducts = productService.getActiveProductsByTotalSold();
    return ResponseEntity.ok(Map.of("products", bestsellerProducts));
  }

  @GetMapping("/slug/{slug}")
  public ResponseEntity<ProductDetailDTO> getProductBySlug(@PathVariable String slug) {
    ProductDetailDTO productDetail = productService.getProductBySlug(slug);
    return ResponseEntity.ok(productDetail);
  }

  @GetMapping("/{id}")
  public ResponseEntity<ProductDetailDTO> getProductById(@PathVariable String id) {
    ProductDetailDTO productDetail = productService.getProductById(id);
    return ResponseEntity.ok(productDetail);
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ProductDetailDTO> createProduct(
      @RequestPart("product") Product product,
      @RequestPart(value = "files", required = true) List<MultipartFile> files) {
    ProductDetailDTO savedProduct = productService.createProduct(product, files);
    return ResponseEntity.ok(savedProduct);
  }

  @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ProductDetailDTO> updateProduct(
      @PathVariable String id,
      @RequestPart("product") Product product,
      @RequestPart(value = "files", required = false) List<MultipartFile> files) {
    ProductDetailDTO updatedProduct = productService.updateProduct(id, product, files);
    return ResponseEntity.ok(updatedProduct);
  }

  @PatchMapping("/stock/{id}")
  public ResponseEntity<Map<String, Object>> updateProductStock(
      @PathVariable String id, @RequestBody UpdateStockRequest request) {
    if (request == null || request.getStock() == null) {
      throw new IllegalArgumentException("Số lượng tồn kho không được để trống");
    }

    Product updated = productService.updateProductStock(id, request.getStock());

    return ResponseEntity.ok(
        Map.of(
            "id", updated.getId(),
            "stock", updated.getStock()));
  }

  @PatchMapping("/status/{id}")
  public ResponseEntity<?> updateProductStatus(
      @PathVariable String id, @RequestBody(required = false) Map<String, Integer> body) {
    Integer status = body != null ? body.get("status") : null;
    if (status == null) {
      throw new IllegalArgumentException("Trạng thái sản phẩm không được để trống");
    }

    Product updated = productService.updateProductStatus(id, status);

    return ResponseEntity.ok(
        Map.of(
            "id", updated.getId(),
            "status", updated.getStatus()));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteProduct(@PathVariable String id) {
    productService.deleteProduct(id);
    return ResponseEntity.noContent().build();
  }

  @PutMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Void> updateProductImages(
      @RequestParam(value = "oldImageIds", required = false) List<String> oldImageIds,
      @RequestParam(value = "productId", required = false) String productId,
      @RequestPart(value = "files", required = false) List<MultipartFile> files) {
    if (productId == null || productId.isBlank()) {
      throw new IllegalArgumentException("Mã sản phẩm không được để trống");
    }
    productService.updateProductImages(files, oldImageIds, productId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/image/{imageId}")
  public ResponseEntity<Void> deleteProductImage(
      @PathVariable String imageId,
      @RequestParam(value = "productId", required = false) String productId) {
    if (productId == null || productId.isBlank()) {
      throw new IllegalArgumentException("Mã sản phẩm không được để trống");
    }
    productService.deleteProductImage(imageId, productId);
    return ResponseEntity.noContent().build();
  }
}
