package com.bookstore.backend.service;

import com.bookstore.backend.dto.CreateOrderItemRequest;
import com.bookstore.backend.dto.CreateOrderRequest;
import com.bookstore.backend.dto.OrderDTO;
import com.bookstore.backend.dto.OrderDetailDTO;
import com.bookstore.backend.entities.Cart;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.OrderDetail;
import com.bookstore.backend.entities.Payment;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.ProductImage;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.utils.ValidationUtils;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

  private static final Comparator<ProductImage> IMAGE_COMPARATOR =
      Comparator.comparing(
              ProductImage::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
          .thenComparing(ProductImage::getId, Comparator.nullsLast(Comparator.naturalOrder()));

  private final OrderRepository orderRepository;
  private final UserRepository userRepository;
  private final ProductRepository productRepository;
  private final CartRepository cartRepository;
  private final PaymentRepository paymentRepository;
  private final MomoService momoService;

  public OrderService(
      OrderRepository orderRepository,
      UserRepository userRepository,
      ProductRepository productRepository,
      CartRepository cartRepository,
      PaymentRepository paymentRepository,
      MomoService momoService) {
    this.orderRepository = orderRepository;
    this.userRepository = userRepository;
    this.productRepository = productRepository;
    this.cartRepository = cartRepository;
    this.paymentRepository = paymentRepository;
    this.momoService = momoService;
  }

  private String generateOrderCode() {
    String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    Random random = new Random();
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 6; i++) {
      sb.append(chars.charAt(random.nextInt(chars.length())));
    }
    return sb.toString();
  }

  private OrderDetailDTO convertToDetailDTO(OrderDetail detail) {
    OrderDetailDTO dto = new OrderDetailDTO();
    dto.setProductId(detail.getProduct() != null ? detail.getProduct().getId() : null);
    dto.setName(detail.getProductName());
    dto.setSaleUnit(detail.getSaleUnit());
    dto.setSpecification(detail.getSpecification());

    if (detail.getProduct() != null
        && detail.getProduct().getImages() != null
        && !detail.getProduct().getImages().isEmpty()) {
      List<String> images =
          detail.getProduct().getImages().stream()
              .sorted(IMAGE_COMPARATOR)
              .map(ProductImage::getImage)
              .collect(Collectors.toList());
      dto.setImages(images);
    } else {
      dto.setImages(Collections.emptyList());
    }

    dto.setQuantity(detail.getQuantity());
    dto.setPrice(detail.getPrice());
    dto.setDiscount(detail.getDiscount());

    return dto;
  }

  private OrderDTO convertToDTO(Order order) {
    OrderDTO dto = new OrderDTO();
    dto.setId(order.getId());
    dto.setOrderCode(order.getOrderCode());
    dto.setFullname(order.getFullname());
    dto.setPhone(order.getPhone());
    dto.setSpeaddress(order.getSpeaddress());
    dto.setCity(order.getCity());
    dto.setWard(order.getWard());
    dto.setPaymethod(order.getPaymethod());
    dto.setStatus(order.getStatus());
    dto.setTotal(order.getTotal());
    dto.setCreatedAt(order.getCreatedAt());
    dto.setAccountEmail(order.getUser() != null ? order.getUser().getEmail() : null);

    if (order.getItems() != null && !order.getItems().isEmpty()) {
      List<OrderDetailDTO> detailDTOs =
          order.getItems().stream().map(this::convertToDetailDTO).collect(Collectors.toList());
      dto.setItems(detailDTOs);
    } else {
      dto.setItems(Collections.emptyList());
    }

    return dto;
  }

  // Order cho admin
  public Page<OrderDTO> getAllOrders(
      int page, int limit, String orderCode, Integer status, LocalDate start, LocalDate end) {
    Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("createdAt").descending());
    Page<Order> orderPage;

    LocalDateTime startDateTime = null;
    LocalDateTime endDateTime = null;
    if (start != null) startDateTime = start.atStartOfDay();
    if (end != null) endDateTime = end.atTime(LocalTime.MAX);

    if ((orderCode != null && !orderCode.isEmpty())
        && status != null
        && startDateTime != null
        && endDateTime != null) {
      orderPage =
          orderRepository.findByOrderCodeContainingIgnoreCaseAndStatusAndCreatedAtBetween(
              orderCode, status, startDateTime, endDateTime, pageable);
    } else if ((orderCode != null && !orderCode.isEmpty())
        && startDateTime != null
        && endDateTime != null) {
      orderPage =
          orderRepository.findByOrderCodeContainingIgnoreCaseAndCreatedAtBetween(
              orderCode, startDateTime, endDateTime, pageable);
    } else if (status != null && startDateTime != null && endDateTime != null) {
      orderPage =
          orderRepository.findByStatusAndCreatedAtBetween(
              status, startDateTime, endDateTime, pageable);
    } else if (startDateTime != null && endDateTime != null) {
      orderPage = orderRepository.findByCreatedAtBetween(startDateTime, endDateTime, pageable);
    } else if ((orderCode != null && !orderCode.isEmpty()) && status != null) {
      orderPage =
          orderRepository.findByOrderCodeContainingIgnoreCaseAndStatus(orderCode, status, pageable);
    } else if (orderCode != null && !orderCode.isEmpty()) {
      orderPage = orderRepository.findByOrderCodeContainingIgnoreCase(orderCode, pageable);
    } else if (status != null) {
      orderPage = orderRepository.findByStatus(status, pageable);
    } else {
      orderPage = orderRepository.findAll(pageable);
    }

    return orderPage.map(this::convertToDTO);
  }

  public Map<Integer, Long> getOrderCountByStatus(List<Integer> statuses) {
    List<Object[]> results = orderRepository.countOrdersByStatus(statuses);
    Map<Integer, Long> map = new HashMap<>();
    for (Object[] row : results) {
      Integer status = (Integer) row[0];
      Long total = (Long) row[1];
      map.put(status, total);
    }

    for (Integer s : statuses) {
      map.putIfAbsent(s, 0L);
    }
    return map;
  }

  public OrderDTO getOrderById(String id) {
    Order order =
        orderRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));
    return convertToDTO(order);
  }

  public OrderDTO getOrderByIdForUser(String id, String userId) {
    Order order =
        orderRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));
    if (userId == null || order.getUser() == null || !userId.equals(order.getUser().getId())) {
      throw new AccessDeniedException("Bạn không có quyền xem đơn hàng của người dùng khác");
    }
    return convertToDTO(order);
  }

  public OrderDTO getOrderByOrderCodeForMomoPayment(String orderCode, String userId) {
    Order order =
        orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));
    if (userId == null || order.getUser() == null || !userId.equals(order.getUser().getId())) {
      throw new AccessDeniedException("Bạn không có quyền thanh toán đơn hàng của người dùng khác");
    }
    if (!"momo".equalsIgnoreCase(order.getPaymethod())
        || !Integer.valueOf(-1).equals(order.getStatus())) {
      throw new IllegalStateException("Đơn hàng không ở trạng thái chờ thanh toán MoMo");
    }
    return convertToDTO(order);
  }

  @Transactional
  public OrderDTO cancelOrderByCustomer(String orderId, String userId) {
    Order order =
        orderRepository
            .findById(orderId)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));
    if (userId == null || order.getUser() == null || !userId.equals(order.getUser().getId())) {
      throw new AccessDeniedException("Bạn không có quyền hủy đơn hàng của người dùng khác");
    }

    Integer currentStatus = order.getStatus();
    if (currentStatus == null || (currentStatus != 0 && currentStatus != -1)) {
      throw new IllegalStateException(
          "Chỉ có thể hủy đơn hàng đang chờ xác nhận hoặc chờ thanh toán");
    }

    if (currentStatus == 0 && "momo".equalsIgnoreCase(order.getPaymethod())) {
      throw new IllegalStateException(
          "Đơn hàng đã thanh toán MoMo vui lòng liên hệ cửa hàng để được hỗ trợ hủy và hoàn tiền");
    }

    if (currentStatus == 0 && order.getItems() != null) {
      for (OrderDetail detail : order.getItems()) {
        Product product = detail.getProduct();
        product.setStock(product.getStock() + detail.getQuantity());
        productRepository.save(product);
      }
    }

    order.setStatus(4);
    Order updatedOrder = orderRepository.save(order);
    return convertToDTO(updatedOrder);
  }

  private boolean isValidAdminStatusTransition(int currentStatus, int nextStatus) {
    if (currentStatus == nextStatus) {
      return true;
    }
    return switch (currentStatus) {
      case -1 -> nextStatus == 4;
      case 0 -> nextStatus == 1 || nextStatus == 4;
      case 1 -> nextStatus == 2 || nextStatus == 4 || nextStatus == 5;
      case 2 -> nextStatus == 3 || nextStatus == 4 || nextStatus == 5;
      case 3 -> nextStatus == 5;
      default -> false; // 4 (Đã hủy) và 5 (Đã trả hàng) là trạng thái kết thúc
    };
  }

  @Transactional
  public OrderDTO updateOrderStatus(String orderId, Integer status) {
    if (status == null || status < -1 || status > 5) {
      throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ");
    }

    Order order =
        orderRepository
            .findById(orderId)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));

    int currentStatus = order.getStatus() != null ? order.getStatus() : -1;
    if (currentStatus == status) {
      return convertToDTO(order);
    }

    if (!isValidAdminStatusTransition(currentStatus, status)) {
      throw new IllegalStateException(
          "Không thể chuyển trạng thái đơn hàng từ " + currentStatus + " sang " + status);
    }

    if ((status == 4 || status == 5)
        && currentStatus >= 0
        && currentStatus != 4
        && currentStatus != 5) {
      // Hoàn tồn kho đúng một lần cho đơn đã trừ kho
      if (order.getItems() != null) {
        for (OrderDetail detail : order.getItems()) {
          Product product = detail.getProduct();
          product.setStock(product.getStock() + detail.getQuantity());
          productRepository.save(product);
        }
      }

      // Hoàn tiền MoMo
      if ("momo".equalsIgnoreCase(order.getPaymethod())) {
        Payment payment =
            paymentRepository
                .findFirstByOrder_OrderCode(order.getOrderCode())
                .orElseThrow(() -> new EntityNotFoundException("Thanh toán không tìm thấy"));

        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", order.getOrderCode());
        payload.put("amount", order.getTotal());
        payload.put("transId", payment.getTransactionId());

        try {
          momoService.refundPayment(payload);
        } catch (Exception e) {
          throw new RuntimeException("Hoàn tiền Momo thất bại " + e.getMessage(), e);
        }

        Payment refundPayment =
            Payment.builder()
                .order(order)
                .paymethod("momo")
                .amount(order.getTotal())
                .transactionId(payment.getTransactionId())
                .status(0)
                .build();

        paymentRepository.save(refundPayment);
      }
    }

    order.setStatus(status);
    Order updatedOrder = orderRepository.save(order);
    return convertToDTO(updatedOrder);
  }

  // Order cho customer
  @Transactional
  public OrderDTO createOrder(CreateOrderRequest request, String userId) {
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Người dùng không tìm thấy"));

    if (request == null) {
      throw new IllegalArgumentException("Thông tin đơn hàng không hợp lệ");
    }

    if (request.getFullname() == null || request.getFullname().isBlank()) {
      throw new IllegalArgumentException("Họ tên người nhận không được để trống");
    }

    if (!ValidationUtils.validatePhone(request.getPhone())) {
      throw new IllegalArgumentException("Số điện thoại không hợp lệ");
    }

    if (request.getSpeaddress() == null
        || request.getSpeaddress().isBlank()
        || request.getCity() == null
        || request.getCity().isBlank()
        || request.getWard() == null
        || request.getWard().isBlank()) {
      throw new IllegalArgumentException("Địa chỉ nhận hàng không được để trống");
    }

    String paymethod =
        request.getPaymethod() != null ? request.getPaymethod().trim().toLowerCase() : "";
    if (!"cod".equals(paymethod) && !"momo".equals(paymethod)) {
      throw new IllegalArgumentException("Phương thức thanh toán không hợp lệ");
    }

    if (request.getItems() == null || request.getItems().isEmpty()) {
      throw new IllegalArgumentException("Đơn hàng phải có ít nhất một sản phẩm");
    }

    // Gộp số lượng theo thứ tự productId cố định (TreeMap) để khóa đồng bộ, tránh deadlock và tràn
    // kho
    Map<String, Integer> requestedQuantities = new TreeMap<>();
    for (CreateOrderItemRequest itemRequest : request.getItems()) {
      if (itemRequest == null
          || itemRequest.getProductId() == null
          || itemRequest.getProductId().isBlank()) {
        throw new IllegalArgumentException("Mã sản phẩm không hợp lệ");
      }
      if (itemRequest.getQuantity() == null || itemRequest.getQuantity() <= 0) {
        throw new IllegalArgumentException("Số lượng sản phẩm phải lớn hơn 0");
      }
      String productId = itemRequest.getProductId().trim();
      long mergedQuantity =
          (long) requestedQuantities.getOrDefault(productId, 0) + itemRequest.getQuantity();
      if (mergedQuantity > CartService.MAX_QUANTITY) {
        throw new IllegalArgumentException(
            "Mỗi sản phẩm chỉ được đặt tối đa " + CartService.MAX_QUANTITY + " đơn vị");
      }
      requestedQuantities.put(productId, (int) mergedQuantity);
    }

    // cod -> status = 0 (chờ xác nhận), momo -> status = -1 (chờ thanh toán)
    int status = "cod".equals(paymethod) ? 0 : -1;

    Order order =
        Order.builder()
            .orderCode(generateOrderCode())
            .fullname(request.getFullname().trim())
            .phone(request.getPhone().trim())
            .speaddress(request.getSpeaddress().trim())
            .city(request.getCity().trim())
            .ward(request.getWard().trim())
            .paymethod(paymethod)
            .status(status)
            .user(user)
            .createdAt(LocalDateTime.now())
            .build();

    List<OrderDetail> details = new ArrayList<>();
    long total = 0L;

    for (Map.Entry<String, Integer> entry : requestedQuantities.entrySet()) {
      String productId = entry.getKey();
      int quantity = entry.getValue();

      Product product =
          productRepository
              .findByIdForUpdate(productId)
              .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));

      if (!Integer.valueOf(1).equals(product.getStatus())) {
        throw new IllegalStateException(product.getName() + " hiện không kinh doanh");
      }

      if (product.getStock() == null || quantity > product.getStock()) {
        throw new IllegalArgumentException(product.getName() + " không đủ số lượng");
      }

      long price = product.getPrice();
      long discount = product.getDiscount() != null ? product.getDiscount() : 0L;

      if ("cod".equals(paymethod)) {
        product.setStock(product.getStock() - quantity);
        productRepository.save(product);
      }

      OrderDetail detail =
          OrderDetail.builder()
              .product(product)
              .order(order)
              .productName(product.getName())
              .saleUnit(product.getSaleUnit())
              .specification(product.getSpecification())
              .quantity(quantity)
              .price(price)
              .discount(discount)
              .build();
      details.add(detail);

      long unitEffectivePrice = discount > 0 ? (price - discount) : price;
      try {
        long lineTotal = Math.multiplyExact(unitEffectivePrice, (long) quantity);
        total = Math.addExact(total, lineTotal);
      } catch (ArithmeticException ex) {
        throw new IllegalArgumentException("Tổng tiền đơn hàng vượt quá giới hạn cho phép");
      }
    }

    order.setItems(details);
    order.setTotal(total);

    Order savedOrder = orderRepository.save(order);

    // Xóa giỏ hàng cho phương thức COD trong cùng transaction
    if ("cod".equals(paymethod)) {
      Cart cart = cartRepository.findByUserId(userId).orElse(null);
      if (cart != null) {
        cartRepository.delete(cart);
      }
    }

    return convertToDTO(savedOrder);
  }

  public OrderDTO getOrderByUserAndCode(String userId, String orderCode) {
    Order order =
        orderRepository
            .findByUserIdAndOrderCode(userId, orderCode)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));
    return convertToDTO(order);
  }

  public Page<OrderDTO> getOrdersByUserAndStatus(
      String userId, int page, int limit, Integer status) {
    Pageable pageable = PageRequest.of(page - 1, limit, Sort.by("createdAt").descending());
    Page<Order> orderPage;

    if (status != null && status >= 0) {
      orderPage = orderRepository.findByUserIdAndStatus(userId, status, pageable);
    } else {
      orderPage = orderRepository.findByUserIdAndStatusGreaterThanEqual(userId, 0, pageable);
    }

    return orderPage.map(this::convertToDTO);
  }

  public OrderDTO getOrderByOrderCode(String orderCode) {
    Order order =
        orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));
    return convertToDTO(order);
  }

  // Tổng doanh thu của tất cả orders có status = 3
  public long getTotalRevenue() {
    Long total = orderRepository.sumTotalByStatus(3);
    return total != null ? total : 0L;
  }

  // Doanh thu của orders có status = 3 tạo trong ngày
  public long getTodayRevenue() {
    LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
    LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
    Long total = orderRepository.sumTotalByStatusAndCreatedAtBetween(3, startOfDay, endOfDay);
    return total != null ? total : 0L;
  }

  // Tổng số lượng sản phẩm đã bán của orders có status = 3
  public long getTotalSoldQuantity() {
    Long totalQty = orderRepository.sumQuantityByStatus(3);
    return totalQty != null ? totalQty : 0L;
  }

  // Tổng số lượng sản phẩm đã bán của orders có status = 3 tạo trong ngày
  public long getTodaySoldQuantity() {
    LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
    LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
    Long totalQty = orderRepository.sumQuantityByStatusAndCreatedAtBetween(3, startOfDay, endOfDay);
    return totalQty != null ? totalQty : 0L;
  }

  // Chạy mỗi 30 phút để xóa order status -1 chưa thanh toán quá 90 phút
  @Scheduled(fixedRate = 30 * 60 * 1000)
  public void cleanupUnpaidOrders() {
    LocalDateTime cutoff = LocalDateTime.now().minusMinutes(90);
    List<Order> expiredOrders = orderRepository.findByStatusAndCreatedAtBefore(-1, cutoff);

    if (!expiredOrders.isEmpty()) {
      orderRepository.deleteAll(expiredOrders);
    }
  }
}
