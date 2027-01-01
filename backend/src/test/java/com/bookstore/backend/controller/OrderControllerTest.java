package com.bookstore.backend.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.dto.CreateOrderItemRequest;
import com.bookstore.backend.dto.CreateOrderRequest;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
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

@ActiveProfiles("test")
@WebMvcTest(OrderController.class)
class OrderControllerTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockBean private OrderService orderService;

  private OrderDTO orderDTO;
  private CreateOrderRequest createOrderRequest;

  @BeforeEach
  void setUp() {
    orderDTO =
        OrderDTO.builder()
            .id("o1")
            .orderCode("ORD001")
            .fullname("Nguyễn Văn A")
            .phone("0901234567")
            .speaddress("123 Nguyễn Trãi")
            .city("Hà Nội")
            .ward("Đống Đa")
            .paymethod("cod")
            .status(0)
            .total(98000L)
            .accountEmail("test@gmail.com")
            .createdAt(LocalDateTime.now())
            .items(List.of())
            .build();

    createOrderRequest =
        CreateOrderRequest.builder()
            .fullname("Nguyễn Văn A")
            .phone("0901234567")
            .speaddress("123 Nguyễn Trãi")
            .city("Hà Nội")
            .ward("Đống Đa")
            .paymethod("cod")
            .items(List.of(CreateOrderItemRequest.builder().productId("p1").quantity(2).build()))
            .build();
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void getAllOrders_shouldReturnOrders() throws Exception {
    Page<OrderDTO> page = new PageImpl<>(List.of(orderDTO));

    Mockito.when(
            orderService.getAllOrders(
                Mockito.eq(1),
                Mockito.eq(12),
                Mockito.any(),
                Mockito.any(),
                Mockito.any(),
                Mockito.any()))
        .thenReturn(page);

    Mockito.when(orderService.getOrderCountByStatus(Mockito.any())).thenReturn(Map.of(0, 5L));

    mockMvc
        .perform(get("/api/order").param("page", "1").param("limit", "12"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orders[0].orderCode").value("ORD001"))
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.totalByStatus[\"0\"]").value(5));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void getOrderById_shouldReturnOrder() throws Exception {
    Mockito.when(orderService.getOrderById("o1")).thenReturn(orderDTO);

    mockMvc
        .perform(get("/api/order/{id}", "o1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderCode").value("ORD001"));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void updateOrderStatus_shouldUpdateStatus() throws Exception {
    orderDTO.setStatus(3);
    Mockito.when(orderService.updateOrderStatus("o1", 3)).thenReturn(orderDTO);

    mockMvc
        .perform(put("/api/order/{id}", "o1").with(csrf()).param("status", "3"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(3));
  }

  @Test
  @WithMockUser(username = "user1", roles = "CUSTOMER")
  void createOrder_shouldReturnCreatedOrder() throws Exception {
    Mockito.when(orderService.createOrder(Mockito.any(), Mockito.eq("user1"))).thenReturn(orderDTO);

    mockMvc
        .perform(
            post("/api/order/user/{userId}", "user1")
                .with(csrf())
                .contentType("application/json")
                .content(objectMapper.writeValueAsString(createOrderRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderCode").value("ORD001"))
        .andExpect(jsonPath("$.total").value(98000));
  }

  @Test
  @WithMockUser(username = "user1", roles = "CUSTOMER")
  void getOrderByUserAndCode_shouldReturnOrder() throws Exception {
    Mockito.when(orderService.getOrderByUserAndCode("user1", "ORD001")).thenReturn(orderDTO);

    mockMvc
        .perform(get("/api/order/user/{userId}/{code}", "user1", "ORD001"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderCode").value("ORD001"));
  }

  @Test
  @WithMockUser(username = "user1", roles = "CUSTOMER")
  void getOrdersByUser_shouldReturnOrders() throws Exception {
    Page<OrderDTO> page = new PageImpl<>(List.of(orderDTO));
    Mockito.when(orderService.getOrdersByUserAndStatus("user1", 1, 12, null)).thenReturn(page);

    mockMvc
        .perform(get("/api/order/user/{userId}", "user1").param("page", "1").param("limit", "12"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orders[0].orderCode").value("ORD001"));
  }

  @Test
  @WithMockUser(username = "user1", roles = "CUSTOMER")
  void cancelMyOrder_shouldReturnCancelledOrder() throws Exception {
    orderDTO.setStatus(4);
    Mockito.when(orderService.cancelOrderByCustomer("o1", "user1")).thenReturn(orderDTO);

    mockMvc
        .perform(patch("/api/order/me/{id}/cancel", "o1").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(4));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void getOrderStats_shouldReturnStats() throws Exception {
    Mockito.when(orderService.getTotalRevenue()).thenReturn(1000000L);
    Mockito.when(orderService.getTodayRevenue()).thenReturn(250000L);
    Mockito.when(orderService.getTotalSoldQuantity()).thenReturn(200L);
    Mockito.when(orderService.getTodaySoldQuantity()).thenReturn(50L);

    mockMvc
        .perform(get("/api/order/statistics"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalRevenue").value(1000000))
        .andExpect(jsonPath("$.todayRevenue").value(250000))
        .andExpect(jsonPath("$.totalSoldQuantity").value(200))
        .andExpect(jsonPath("$.todaySoldQuantity").value(50));
  }
}
