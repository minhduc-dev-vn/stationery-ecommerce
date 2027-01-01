package com.bookstore.backend.controller;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.service.BrandService;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/brand")
@CrossOrigin(origins = "*")
public class BrandController {

  private final BrandService brandService;

  public BrandController(BrandService brandService) {
    this.brandService = brandService;
  }

  @GetMapping
  public ResponseEntity<?> getAllBrands(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) String q) {
    Page<Brand> brandPage = brandService.getAllBrands(page, limit, q);

    return ResponseEntity.ok(
        Map.of(
            "brands", brandPage.getContent(),
            "totalPages", brandPage.getTotalPages(),
            "total", brandPage.getTotalElements()));
  }

  @GetMapping("/all")
  public ResponseEntity<List<Brand>> getAllBrands1() {
    List<Brand> brands = brandService.getAllBrands1();
    return ResponseEntity.ok(brands);
  }

  @GetMapping("/{id}")
  public ResponseEntity<Brand> getBrandById(@PathVariable String id) {
    return brandService
        .getBrandById(id)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @PostMapping
  public Brand createBrand(@RequestBody Brand brand) {
    return brandService.createBrand(brand);
  }

  @PutMapping("/{id}")
  public ResponseEntity<Brand> updateBrand(@PathVariable String id, @RequestBody Brand brand) {
    Brand updated = brandService.updateBrand(id, brand);
    if (updated != null) {
      return ResponseEntity.ok(updated);
    }
    return ResponseEntity.notFound().build();
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteBrand(@PathVariable String id) {
    brandService.deleteBrand(id);
    return ResponseEntity.noContent().build();
  }
}
