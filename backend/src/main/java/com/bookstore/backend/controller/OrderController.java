package com.bookstore.backend.controller;

import com.bookstore.backend.dto.CreateOrderRequest;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.security.SecurityUtils;
import com.bookstore.backend.security.UserRole;
import com.bookstore.backend.service.OrderService;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/order")
public class OrderController {

  private final OrderService orderService;

  public OrderController(OrderService orderService) {
    this.orderService = orderService;
  }

  // order cho admin / nhân viên bán hàng
  @GetMapping
  public ResponseEntity<?> getAllOrders(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) Integer status,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate start,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate end) {
    Page<OrderDTO> orderPage = orderService.getAllOrders(page, limit, q, status, start, end);

    List<Integer> statuses = Arrays.asList(0, 3, 4, 5);
    Map<Integer, Long> totalByStatus = orderService.getOrderCountByStatus(statuses);

    return ResponseEntity.ok(
        Map.of(
            "orders", orderPage.getContent(),
            "totalPages", orderPage.getTotalPages(),
            "total", orderPage.getTotalElements(),
            "totalByStatus", totalByStatus));
  }

  @GetMapping("/{id}")
  public ResponseEntity<OrderDTO> getOrderById(@PathVariable String id) {
    OrderDTO orderDTO;
    if (SecurityUtils.hasRole(UserRole.ADMIN) || SecurityUtils.hasRole(UserRole.SALES_STAFF)) {
      orderDTO = orderService.getOrderById(id);
    } else {
      orderDTO = orderService.getOrderByIdForUser(id, SecurityUtils.requireCurrentUserId());
    }
    return ResponseEntity.ok(orderDTO);
  }

  @PutMapping("/{id}")
  public ResponseEntity<OrderDTO> updateOrderStatus(
      @PathVariable("id") String orderId, @RequestParam Integer status) {
    OrderDTO updatedOrder = orderService.updateOrderStatus(orderId, status);
    return ResponseEntity.ok(updatedOrder);
  }

  // order cho customer (endpoint cá nhân chuẩn /me)
  @PostMapping("/me")
  public ResponseEntity<OrderDTO> createMyOrder(@RequestBody CreateOrderRequest request) {
    OrderDTO createdOrder = orderService.createOrder(request, SecurityUtils.requireCurrentUserId());
    return ResponseEntity.ok(createdOrder);
  }

  @GetMapping("/me")
  public ResponseEntity<?> getMyOrders(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) Integer status) {
    Page<OrderDTO> orderPage =
        orderService.getOrdersByUserAndStatus(
            SecurityUtils.requireCurrentUserId(), page, limit, status);

    return ResponseEntity.ok(
        Map.of(
            "orders", orderPage.getContent(),
            "totalPages", orderPage.getTotalPages(),
            "total", orderPage.getTotalElements()));
  }

  @GetMapping("/me/{orderCode}")
  public ResponseEntity<OrderDTO> getMyOrderByCode(@PathVariable String orderCode) {
    OrderDTO order =
        orderService.getOrderByUserAndCode(SecurityUtils.requireCurrentUserId(), orderCode);
    return ResponseEntity.ok(order);
  }

  @PatchMapping("/me/{id}/cancel")
  public ResponseEntity<OrderDTO> cancelMyOrder(@PathVariable String id) {
    OrderDTO cancelledOrder =
        orderService.cancelOrderByCustomer(id, SecurityUtils.requireCurrentUserId());
    return ResponseEntity.ok(cancelledOrder);
  }

  // order cho customer (giữ đường dẫn cũ có kiểm tra chủ sở hữu)
  @PostMapping("/user/{userId}")
  public ResponseEntity<OrderDTO> createOrder(
      @RequestBody CreateOrderRequest request, @PathVariable String userId) {
    SecurityUtils.requireCurrentUserMatches(userId);
    OrderDTO createdOrder = orderService.createOrder(request, userId);
    return ResponseEntity.ok(createdOrder);
  }

  @GetMapping("/user/{userId}/{orderCode}")
  public ResponseEntity<OrderDTO> getOrderByUserAndCode(
      @PathVariable String userId, @PathVariable String orderCode) {
    SecurityUtils.requireCurrentUserMatches(userId);
    OrderDTO order = orderService.getOrderByUserAndCode(userId, orderCode);
    return ResponseEntity.ok(order);
  }

  @GetMapping("/user/{userId}")
  public ResponseEntity<?> getOrdersByUser(
      @PathVariable String userId,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "12") int limit,
      @RequestParam(required = false) Integer status) {
    SecurityUtils.requireCurrentUserMatches(userId);
    Page<OrderDTO> orderPage = orderService.getOrdersByUserAndStatus(userId, page, limit, status);

    return ResponseEntity.ok(
        Map.of(
            "orders", orderPage.getContent(),
            "totalPages", orderPage.getTotalPages(),
            "total", orderPage.getTotalElements()));
  }

  @GetMapping("/statistics")
  public ResponseEntity<Map<String, Object>> getOrderStats() {
    long totalRevenue = orderService.getTotalRevenue();
    long todayRevenue = orderService.getTodayRevenue();
    long totalSoldQuantity = orderService.getTotalSoldQuantity();
    long todaySoldQuantity = orderService.getTodaySoldQuantity();

    Map<String, Object> stats =
        Map.of(
            "totalRevenue", totalRevenue,
            "todayRevenue", todayRevenue,
            "totalSoldQuantity", totalSoldQuantity,
            "todaySoldQuantity", todaySoldQuantity);

    return ResponseEntity.ok(stats);
  }
}
