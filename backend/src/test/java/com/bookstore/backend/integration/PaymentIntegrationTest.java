package com.bookstore.backend.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.Payment;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.UserRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(roles = "ADMIN")
public class PaymentIntegrationTest {

  @Autowired private MockMvc mockMvc;

  @Autowired private UserRepository userRepository;
  @Autowired private PaymentRepository paymentRepository;
  @Autowired private OrderRepository orderRepository;

  private Order order;

  @BeforeEach
  void setup() {
    paymentRepository.deleteAll();
    orderRepository.deleteAll();
    userRepository.deleteAll();

    User user =
        userRepository.save(
            User.builder()
                .email("pay@test.com")
                .fullname("Payment User")
                .password("123")
                .role(3)
                .status(1)
                .build());

    order =
        orderRepository.save(
            Order.builder()
                .orderCode("PAY1")
                .fullname("Customer")
                .phone("0361234567")
                .speaddress("Addr")
                .city("City")
                .ward("Ward")
                .paymethod("momo")
                .user(user)
                .status(1)
                .total(98000L)
                .createdAt(LocalDateTime.now())
                .build());
  }

  @Test
  void getAllPayments_shouldReturnAll() throws Exception {
    paymentRepository.save(
        Payment.builder()
            .order(order)
            .paymethod("momo")
            .transactionId("tx-111")
            .amount(98000L)
            .status(1)
            .build());

    mockMvc
        .perform(get("/api/payment").param("page", "1").param("limit", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.payments").isArray())
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void getAllPayments_filterByOrderCode() throws Exception {
    paymentRepository.save(
        Payment.builder()
            .order(order)
            .paymethod("momo")
            .transactionId("tx-222")
            .amount(98000L)
            .status(1)
            .build());

    mockMvc
        .perform(get("/api/payment").param("page", "1").param("limit", "10").param("q", "PAY1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.payments[0].orderCode").value("PAY1"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void getAllPayments_filterByStatus() throws Exception {
    paymentRepository.save(
        Payment.builder()
            .order(order)
            .paymethod("momo")
            .transactionId("tx-333")
            .amount(98000L)
            .status(1)
            .build());

    mockMvc
        .perform(get("/api/payment").param("page", "1").param("limit", "10").param("status", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.payments[0].status").value(1))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void getAllPayments_filterByOrderCodeAndStatus() throws Exception {
    paymentRepository.save(
        Payment.builder()
            .order(order)
            .paymethod("momo")
            .transactionId("tx-444")
            .amount(98000L)
            .status(1)
            .build());

    mockMvc
        .perform(
            get("/api/payment")
                .param("page", "1")
                .param("limit", "10")
                .param("q", "PAY1")
                .param("status", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.payments[0].orderCode").value("PAY1"))
        .andExpect(jsonPath("$.payments[0].status").value(1))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void createPayment_shouldSaveSuccessfully() {
    Payment payment =
        paymentRepository.save(
            Payment.builder()
                .order(order)
                .paymethod("momo")
                .transactionId("tx-999")
                .amount(150000L)
                .status(1)
                .build());

    assertThat(payment.getId()).isNotNull();
    assertThat(payment.getOrder().getOrderCode()).isEqualTo("PAY1");
  }
}
