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
import com.bookstore.backend.entities.VoucherUsageStatus;
import com.bookstore.backend.repository.CartRepository;
import com.bookstore.backend.repository.OrderRepository;
import com.bookstore.backend.repository.PaymentRepository;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.utils.ValidationUtils;
import jakarta.persistence.EntityNotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OrderService {

  static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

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
  private final VoucherService voucherService;
  private Clock clock = Clock.system(VIETNAM_ZONE);

  @Autowired(required = false)
  private TransactionTemplate transactionTemplate;

  public OrderService(
      OrderRepository orderRepository,
      UserRepository userRepository,
      ProductRepository productRepository,
      CartRepository cartRepository,
      PaymentRepository paymentRepository,
      MomoService momoService) {
    this(
        orderRepository,
        userRepository,
        productRepository,
        cartRepository,
        paymentRepository,
        momoService,
        null);
  }

  @Autowired
  public OrderService(
      OrderRepository orderRepository,
      UserRepository userRepository,
      ProductRepository productRepository,
      CartRepository cartRepository,
      PaymentRepository paymentRepository,
      MomoService momoService,
      VoucherService voucherService) {
    this.orderRepository = orderRepository;
    this.userRepository = userRepository;
    this.productRepository = productRepository;
    this.cartRepository = cartRepository;
    this.paymentRepository = paymentRepository;
    this.momoService = momoService;
    this.voucherService = voucherService;
  }

  void setClock(Clock clock) {
    this.clock = clock;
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
    long total = order.getTotal() != null ? order.getTotal() : 0L;
    long voucherDiscount = order.getVoucherDiscount() != null ? order.getVoucherDiscount() : 0L;
    long subtotal =
        (order.getSubtotal() != null && order.getSubtotal() > 0L)
            ? order.getSubtotal()
            : (total + voucherDiscount);
    dto.setSubtotal(subtotal);
    dto.setVoucherCode(order.getVoucherCode());
    dto.setVoucherDiscount(voucherDiscount);
    dto.setTotal(total);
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

  // Order cho admin: tìm theo mã đơn, họ tên hoặc SĐT người nhận, kết hợp trạng thái và khoảng ngày
  public Page<OrderDTO> getAllOrders(
      int page, int limit, String q, Integer status, LocalDate start, LocalDate end) {
    if (start != null && end != null && start.isAfter(end)) {
      throw new IllegalArgumentException("Ngày bắt đầu không được lớn hơn ngày kết thúc");
    }

    int safePage = Math.max(page, 1);
    int safeLimit = Math.min(Math.max(limit, 1), 100);
    Pageable pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by("createdAt").descending());

    String keyword = (q != null && !q.trim().isEmpty()) ? q.trim() : null;
    LocalDateTime startDateTime = start != null ? start.atStartOfDay() : null;
    LocalDateTime endExclusiveDateTime = end != null ? end.plusDays(1).atStartOfDay() : null;

    Page<Order> orderPage =
        orderRepository.findAdminOrders(
            keyword, status, startDateTime, endExclusiveDateTime, pageable);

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

  private <T> T executeInTx(Supplier<T> action) {
    if (transactionTemplate != null) {
      return transactionTemplate.execute(status -> action.get());
    }
    return action.get();
  }

  private void restoreOrderStockLocked(Order order) {
    if (order.getItems() == null || order.getItems().isEmpty()) {
      return;
    }

    // Khóa sản phẩm theo thứ tự productId cố định giống createOrder() để tránh deadlock và tránh
    // ghi đè tồn kho mới từ giao dịch khác
    Map<String, Integer> restoreQuantities = new TreeMap<>();
    for (OrderDetail detail : order.getItems()) {
      if (detail.getProduct() != null && detail.getProduct().getId() != null) {
        restoreQuantities.merge(detail.getProduct().getId(), detail.getQuantity(), Integer::sum);
      }
    }

    for (Map.Entry<String, Integer> entry : restoreQuantities.entrySet()) {
      Product lockedProduct =
          productRepository
              .findByIdForUpdate(entry.getKey())
              .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));
      int currentStock = lockedProduct.getStock() != null ? lockedProduct.getStock() : 0;
      lockedProduct.setStock(currentStock + entry.getValue());
      productRepository.save(lockedProduct);
    }
  }

  @Transactional
  public OrderDTO cancelOrderByCustomer(String orderId, String userId) {
    Order order =
        orderRepository
            .findByIdForUpdate(orderId)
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

    // Chỉ hoàn kho cho đơn COD đã trừ kho (status == 0); đơn -1 chưa từng trừ kho
    if (currentStatus == 0) {
      restoreOrderStockLocked(order);
    }

    if (voucherService != null) {
      VoucherUsageStatus targetUsageStatus =
          currentStatus == -1 ? VoucherUsageStatus.RELEASED : VoucherUsageStatus.REFUNDED;
      voucherService.releaseOrRefundVoucherForOrderLocked(order.getId(), targetUsageStatus);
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

  private record RefundPreparation(
      OrderDTO immediateResult, String orderCode, Long total, String transactionId) {}

  public OrderDTO updateOrderStatus(String orderId, Integer status) {
    if (status == null || status < -1 || status > 5) {
      throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ");
    }

    // Giao dịch ngắn 1: khóa Order, kiểm tra chuyển trạng thái.
    // Nếu không cần gọi API hoàn tiền MoMo -> xử lý hoàn kho (nếu hủy/trả đơn đã trừ kho) và lưu
    // ngay. Nếu cần hoàn tiền MoMo -> lấy thông tin thanh toán rồi nhả khóa DB trước khi gọi HTTP.
    RefundPreparation prep =
        executeInTx(
            () -> {
              Order order =
                  orderRepository
                      .findByIdForUpdate(orderId)
                      .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));

              int currentStatus = order.getStatus() != null ? order.getStatus() : -1;
              if (currentStatus == status) {
                return new RefundPreparation(convertToDTO(order), null, null, null);
              }

              if (!isValidAdminStatusTransition(currentStatus, status)) {
                throw new IllegalStateException(
                    "Không thể chuyển trạng thái đơn hàng từ " + currentStatus + " sang " + status);
              }

              boolean needsRestock =
                  (status == 4 || status == 5)
                      && currentStatus >= 0
                      && currentStatus != 4
                      && currentStatus != 5;

              if (needsRestock && "momo".equalsIgnoreCase(order.getPaymethod())) {
                if (paymentRepository.existsByOrder_OrderCodeAndStatus(order.getOrderCode(), 0)) {
                  throw new IllegalStateException("Đơn hàng MoMo này đã được hoàn tiền trước đó");
                }
                Payment paidPayment =
                    paymentRepository
                        .findFirstByOrder_OrderCodeAndStatus(order.getOrderCode(), 1)
                        .or(
                            () ->
                                paymentRepository.findFirstByOrder_OrderCode(order.getOrderCode()))
                        .orElseThrow(
                            () -> new EntityNotFoundException("Thanh toán không tìm thấy"));

                return new RefundPreparation(
                    null, order.getOrderCode(), order.getTotal(), paidPayment.getTransactionId());
              }

              if (needsRestock) {
                restoreOrderStockLocked(order);
              }

              // Hoàn/giải phóng lượt voucher đúng 1 lần khi hủy đơn trước khi giao (không tự cấp
              // lại lượt cho đơn đã giao rồi trả hàng status=5)
              if (voucherService != null && status == 4) {
                VoucherUsageStatus targetUsageStatus =
                    currentStatus == -1 ? VoucherUsageStatus.RELEASED : VoucherUsageStatus.REFUNDED;
                voucherService.releaseOrRefundVoucherForOrderLocked(
                    order.getId(), targetUsageStatus);
              }

              order.setStatus(status);
              Order updatedOrder = orderRepository.save(order);
              return new RefundPreparation(convertToDTO(updatedOrder), null, null, null);
            });

    if (prep.immediateResult() != null) {
      return prep.immediateResult();
    }

    // Gọi hoàn tiền MoMo NGOÀI DB lock (MomoService.refundPayment tự giữ guard single-JVM theo
    // orderCode cho các trạng thái IN_FLIGHT / UNKNOWN_RECONCILIATION_REQUIRED / SUCCEEDED, ngăn
    // gọi trùng khi 2 yêu cầu đã cùng chuẩn bị hoàn tiền hoặc khi Admin thao tác lại sau timeout).
    Map<String, Object> payload = new HashMap<>();
    payload.put("orderId", prep.orderCode());
    payload.put("amount", prep.total());
    payload.put("transId", prep.transactionId());

    try {
      momoService.refundPayment(payload);
    } catch (IllegalStateException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new IllegalStateException("Hoàn tiền MoMo thất bại: " + ex.getMessage(), ex);
    }

    // Giao dịch ngắn 2: khóa lại Order, kiểm tra lại trạng thái tránh hoàn kho/hoàn tiền trùng,
    // khóa Product theo thứ tự productId để hoàn kho, ghi nhận Payment(status=0) và cập nhật Order
    return executeInTx(
        () -> {
          Order lockedOrder =
              orderRepository
                  .findByIdForUpdate(orderId)
                  .orElseThrow(() -> new EntityNotFoundException("Đơn hàng không tìm thấy"));

          int recheckedStatus = lockedOrder.getStatus() != null ? lockedOrder.getStatus() : -1;
          if (recheckedStatus == status) {
            return convertToDTO(lockedOrder);
          }

          if (recheckedStatus == 4
              || recheckedStatus == 5
              || paymentRepository.existsByOrder_OrderCodeAndStatus(
                  lockedOrder.getOrderCode(), 0)) {
            throw new IllegalStateException(
                "Đơn hàng đã được hủy hoặc hoàn tiền bởi giao dịch khác; cần đối soát");
          }

          if (!isValidAdminStatusTransition(recheckedStatus, status)) {
            throw new IllegalStateException(
                "Trạng thái đơn hàng đã thay đổi trong lúc chờ hoàn tiền; cần đối soát");
          }

          if (recheckedStatus >= 0) {
            restoreOrderStockLocked(lockedOrder);
          }

          paymentRepository.save(
              Payment.builder()
                  .order(lockedOrder)
                  .paymethod("momo")
                  .amount(lockedOrder.getTotal())
                  .transactionId(prep.transactionId())
                  .status(0)
                  .build());

          // Chỉ hoàn lượt voucher cho đơn MoMo đã thanh toán bị hủy sau khi hoàn tiền thành công
          // (không hoàn lượt cho đơn đã giao rồi trả hàng status=5)
          if (voucherService != null && status == 4) {
            voucherService.releaseOrRefundVoucherForOrderLocked(
                lockedOrder.getId(), VoucherUsageStatus.REFUNDED);
          }

          lockedOrder.setStatus(status);
          Order updatedOrder = orderRepository.save(lockedOrder);
          return convertToDTO(updatedOrder);
        });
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
            .createdAt(LocalDateTime.now(clock))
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
    order.setSubtotal(total);

    VoucherService.VoucherRedemptionResult voucherResult = null;
    if (request.getVoucherCode() != null && !request.getVoucherCode().isBlank()) {
      if (voucherService == null) {
        throw new IllegalStateException("Dịch vụ mã giảm giá chưa sẵn sàng");
      }
      voucherResult =
          voucherService.prepareAndLockVoucherForOrder(
              request.getVoucherCode(), userId, total, paymethod);
      order.setVoucher(voucherResult.voucher());
      order.setVoucherCode(voucherResult.voucher().getCode());
      order.setVoucherDiscount(voucherResult.discountAmount());
      order.setTotal(voucherResult.finalTotal());
    } else {
      order.setVoucherDiscount(0L);
      order.setTotal(total);
    }

    if (request.getExpectedTotal() != null
        && !request.getExpectedTotal().equals(order.getTotal())) {
      throw new IllegalStateException("Giá trị đơn hàng đã thay đổi, vui lòng kiểm tra lại");
    }

    Order savedOrder = orderRepository.save(order);

    if (voucherResult != null) {
      VoucherUsageStatus initialStatus =
          "cod".equals(paymethod) ? VoucherUsageStatus.USED : VoucherUsageStatus.RESERVED;
      voucherService.recordVoucherUsage(
          voucherResult.voucher(), user, savedOrder, voucherResult.discountAmount(), initialStatus);
    }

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

  // Doanh thu của orders có status = 3 tạo trong ngày theo múi giờ Việt Nam (UTC+7), dùng khoảng
  // nửa mở [startOfDay, startOfNextDay) để tránh lỗi làm tròn DATETIME của MySQL
  public long getTodayRevenue() {
    LocalDate todayVn = LocalDate.now(clock);
    LocalDateTime startOfDay = todayVn.atStartOfDay();
    LocalDateTime startOfNextDay = todayVn.plusDays(1).atStartOfDay();
    Long total = orderRepository.sumTotalByStatusAndCreatedAtRange(3, startOfDay, startOfNextDay);
    return total != null ? total : 0L;
  }

  // Tổng số lượng sản phẩm đã bán của orders có status = 3
  public long getTotalSoldQuantity() {
    Long totalQty = orderRepository.sumQuantityByStatus(3);
    return totalQty != null ? totalQty : 0L;
  }

  // Tổng số lượng sản phẩm đã bán của orders có status = 3 tạo trong ngày theo múi giờ Việt Nam
  // (UTC+7), dùng khoảng nửa mở [startOfDay, startOfNextDay)
  public long getTodaySoldQuantity() {
    LocalDate todayVn = LocalDate.now(clock);
    LocalDateTime startOfDay = todayVn.atStartOfDay();
    LocalDateTime startOfNextDay = todayVn.plusDays(1).atStartOfDay();
    Long totalQty =
        orderRepository.sumQuantityByStatusAndCreatedAtRange(3, startOfDay, startOfNextDay);
    return totalQty != null ? totalQty : 0L;
  }

  // Chạy mỗi 30 phút để xóa order status -1 chưa thanh toán quá 90 phút.
  // Khóa từng đơn hàng trước khi xóa để không xung đột với IPN MoMo vừa thanh toán thành công.
  @Scheduled(fixedRate = 30 * 60 * 1000)
  public void cleanupUnpaidOrders() {
    LocalDateTime cutoff = LocalDateTime.now(clock).minusMinutes(90);
    List<Order> expiredOrders = orderRepository.findByStatusAndCreatedAtBefore(-1, cutoff);

    for (Order candidate : expiredOrders) {
      executeInTx(
          () -> {
            Order locked = orderRepository.findByIdForUpdate(candidate.getId()).orElse(null);
            if (locked != null
                && Integer.valueOf(-1).equals(locked.getStatus())
                && !paymentRepository.existsByOrder_Id(locked.getId())) {
              if (voucherService != null) {
                voucherService.releaseAndDeleteUsageForExpiredOrderLocked(locked.getId());
              }
              orderRepository.delete(locked);
            }
            return null;
          });
    }
  }
}
