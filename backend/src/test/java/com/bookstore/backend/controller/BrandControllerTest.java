package com.bookstore.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.Brand;
import com.bookstore.backend.service.BrandService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BrandController.class)
@ActiveProfiles("test")
class BrandControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private BrandService brandService;

  private final ObjectMapper mapper = JsonMapper.builder().addModule(new JavaTimeModule()).build();

  private Brand mockBrand() {
    return Brand.builder()
        .id("br1")
        .name("Nét Mực")
        .slug("net-muc")
        .createdAt(LocalDateTime.now())
        .build();
  }

  @Test
  @WithMockUser
  void getAllBrands_shouldReturnPage() throws Exception {
    Page<Brand> page = new PageImpl<>(List.of(mockBrand()));

    Mockito.when(brandService.getAllBrands(anyInt(), anyInt(), anyString())).thenReturn(page);

    mockMvc
        .perform(get("/api/brand").param("page", "1").param("limit", "12").param("q", "mực"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.brands[0].id").value("br1"))
        .andExpect(jsonPath("$.brands[0].name").value("Nét Mực"))
        .andExpect(jsonPath("$.totalPages").value(1))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  @WithMockUser
  void getAllBrands1_shouldReturnList() throws Exception {
    Mockito.when(brandService.getAllBrands1()).thenReturn(List.of(mockBrand()));

    mockMvc
        .perform(get("/api/brand/all"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value("br1"))
        .andExpect(jsonPath("$[0].name").value("Nét Mực"));
  }

  @Test
  @WithMockUser
  void getBrandById_found() throws Exception {
    Mockito.when(brandService.getBrandById("br1")).thenReturn(Optional.of(mockBrand()));

    mockMvc
        .perform(get("/api/brand/{id}", "br1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("br1"))
        .andExpect(jsonPath("$.name").value("Nét Mực"));
  }

  @Test
  @WithMockUser
  void getBrandById_notFound() throws Exception {
    Mockito.when(brandService.getBrandById("404")).thenReturn(Optional.empty());

    mockMvc.perform(get("/api/brand/{id}", "404")).andExpect(status().isNotFound());
  }

  @Test
  @WithMockUser
  void createBrand_shouldReturnBrand() throws Exception {
    Brand brand = mockBrand();
    Mockito.when(brandService.createBrand(any())).thenReturn(brand);

    mockMvc
        .perform(
            post("/api/brand")
                .with(csrf())
                .contentType("application/json")
                .content(mapper.writeValueAsString(brand)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("br1"))
        .andExpect(jsonPath("$.name").value("Nét Mực"));
  }

  @Test
  @WithMockUser
  void updateBrand_shouldUpdate() throws Exception {
    Brand updated = mockBrand();
    updated.setName("Bàn Gọn");

    Mockito.when(brandService.updateBrand(eq("br1"), any())).thenReturn(updated);

    mockMvc
        .perform(
            put("/api/brand/{id}", "br1")
                .with(csrf())
                .contentType("application/json")
                .content(mapper.writeValueAsString(updated)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Bàn Gọn"));
  }

  @Test
  @WithMockUser
  void updateBrand_notFound() throws Exception {
    Mockito.when(brandService.updateBrand(eq("404"), any())).thenReturn(null);

    mockMvc
        .perform(
            put("/api/brand/{id}", "404")
                .with(csrf())
                .contentType("application/json")
                .content(mapper.writeValueAsString(mockBrand())))
        .andExpect(status().isNotFound());
  }

  @Test
  @WithMockUser
  void deleteBrand_shouldReturn204() throws Exception {
    Mockito.doNothing().when(brandService).deleteBrand("br1");

    mockMvc
        .perform(delete("/api/brand/{id}", "br1").with(csrf()))
        .andExpect(status().isNoContent());
  }
}
