package com.bookstore.backend.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.dto.MomoResponse;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.service.MomoService;
import com.bookstore.backend.service.OrderService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MomoController.class)
@ActiveProfiles("test")
class MomoControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private MomoService momoService;

  @MockBean private OrderService orderService;

  // Thanh toán bằng Momo (kiểm tra đúng chủ đơn hàng)
  @Test
  @WithMockUser(username = "u1", roles = "CUSTOMER")
  void payWithMomo_success() throws Exception {

    OrderDTO order =
        OrderDTO.builder()
            .orderCode("ORD123")
            .fullname("Nguyen Van A")
            .total(150000L)
            .createdAt(LocalDateTime.now())
            .build();

    MomoResponse response =
        MomoResponse.builder()
            .payUrl("https://momo.test/pay")
            .qrCodeUrl("https://momo.test/qr.png")
            .resultCode(0)
            .build();

    Mockito.when(orderService.getOrderByOrderCodeForMomoPayment("ORD123", "u1")).thenReturn(order);

    Mockito.when(momoService.createPayment(order)).thenReturn(response);

    mockMvc
        .perform(post("/api/payment/momo/qr/{orderCode}", "ORD123").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.payUrl").value("https://momo.test/pay"))
        .andExpect(jsonPath("$.resultCode").value(0));
  }

  // Redirect resultCode=0 chỉ điều hướng về trạng thái pending, KHÔNG tự đánh dấu đã thanh toán
  @Test
  @WithMockUser
  void redirect_success_flow_redirectsPendingWithoutMutatingPayment() throws Exception {

    mockMvc
        .perform(
            get("/api/payment/momo/redirect")
                .param("resultCode", "0")
                .param("orderId", "ORD123")
                .param("transId", "123")
                .param("message", "OK"))
        .andExpect(status().isFound())
        .andExpect(
            header()
                .string(
                    "Location",
                    "http://localhost:5173/order-result?result=pending&orderCode=ORD123"));

    Mockito.verifyNoInteractions(momoService);
  }

  // Redirect thiếu orderId điều hướng về trang chủ, không gọi xử lý thanh toán
  @Test
  @WithMockUser
  void redirect_missingOrderId_redirectsHomeWithoutMutatingPayment() throws Exception {

    mockMvc
        .perform(get("/api/payment/momo/redirect").param("resultCode", "0"))
        .andExpect(status().isFound())
        .andExpect(header().string("Location", "http://localhost:5173/"));

    Mockito.verifyNoInteractions(momoService);
  }

  // Xử lý khi hủy thanh toán
  @Test
  @WithMockUser
  void redirect_cancel_flow() throws Exception {

    mockMvc
        .perform(get("/api/payment/momo/redirect").param("resultCode", "1"))
        .andExpect(status().isFound())
        .andExpect(header().string("Location", "http://localhost:5173/"));

    Mockito.verifyNoInteractions(momoService);
  }

  @Test
  @WithMockUser
  void ipn_invalidSignature_shouldReturn400() throws Exception {
    Mockito.when(momoService.validateSignature(Mockito.anyMap())).thenReturn(false);

    mockMvc
        .perform(
            post("/api/payment/momo/ipn")
                .with(csrf())
                .contentType("application/json")
                .content("{\"orderId\":\"ORD123\",\"resultCode\":0,\"signature\":\"bad\"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser
  void ipn_validSignatureSuccess_shouldProcessPayment() throws Exception {
    Mockito.when(momoService.validateSignature(Mockito.anyMap())).thenReturn(true);
    Mockito.when(momoService.handleSuccessfulPayment(Mockito.anyMap())).thenReturn(true);

    mockMvc
        .perform(
            post("/api/payment/momo/ipn")
                .with(csrf())
                .contentType("application/json")
                .content("{\"orderId\":\"ORD123\",\"resultCode\":0,\"signature\":\"ok\"}"))
        .andExpect(status().isNoContent());

    Mockito.verify(momoService).handleSuccessfulPayment(Mockito.anyMap());
  }
}
