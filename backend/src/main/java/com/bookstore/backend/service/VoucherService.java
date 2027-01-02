package com.bookstore.backend.service;

import com.bookstore.backend.dto.CreateOrderItemRequest;
import com.bookstore.backend.dto.VoucherDTO;
import com.bookstore.backend.dto.VoucherRequest;
import com.bookstore.backend.dto.VoucherUsageDTO;
import com.bookstore.backend.dto.VoucherValidateRequest;
import com.bookstore.backend.dto.VoucherValidateResponse;
import com.bookstore.backend.entities.Order;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.User;
import com.bookstore.backend.entities.Voucher;
import com.bookstore.backend.entities.VoucherDiscountType;
import com.bookstore.backend.entities.VoucherStatus;
import com.bookstore.backend.entities.VoucherUsage;
import com.bookstore.backend.entities.VoucherUsageStatus;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.VoucherRepository;
import com.bookstore.backend.repository.VoucherUsageRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VoucherService {

  static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
  private static final Set<VoucherUsageStatus> ACTIVE_USAGE_STATUSES =
      EnumSet.of(VoucherUsageStatus.RESERVED, VoucherUsageStatus.USED);
  private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{3,50}$");
  private static final long MOMO_MIN_PAYABLE_VND = 1000L;

  private final VoucherRepository voucherRepository;
  private final VoucherUsageRepository voucherUsageRepository;
  private final ProductRepository productRepository;
  private Clock clock = Clock.system(VIETNAM_ZONE);

  public VoucherService(
      VoucherRepository voucherRepository,
      VoucherUsageRepository voucherUsageRepository,
      ProductRepository productRepository) {
    this.voucherRepository = voucherRepository;
    this.voucherUsageRepository = voucherUsageRepository;
    this.productRepository = productRepository;
  }

  void setClock(Clock clock) {
    this.clock = clock;
  }

  public record VoucherCalculation(long subtotal, long discountAmount, long finalTotal) {}

  public record VoucherRedemptionResult(
      Voucher voucher, long subtotal, long discountAmount, long finalTotal) {}

  public static String normalizeCode(String rawCode) {
    if (rawCode == null) {
      return "";
    }
    return rawCode.trim().toUpperCase(Locale.ROOT);
  }

  private String formatVnd(long amount) {
    NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
    return nf.format(amount) + "đ";
  }

  public VoucherStatus computeStatus(Voucher voucher, LocalDateTime now) {
    if (!Boolean.TRUE.equals(voucher.getActive())) {
      return VoucherStatus.PAUSED;
    }
    if (voucher.getStartAt() != null && now.isBefore(voucher.getStartAt())) {
      return VoucherStatus.UPCOMING;
    }
    if (voucher.getEndAt() != null && !now.isBefore(voucher.getEndAt())) {
      return VoucherStatus.EXPIRED;
    }
    int used = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
    int limit = voucher.getUsageLimit() != null ? voucher.getUsageLimit() : 0;
    if (used >= limit) {
      return VoucherStatus.EXHAUSTED;
    }
    return VoucherStatus.ACTIVE;
  }

  private VoucherDTO convertToDTO(Voucher voucher, LocalDateTime now, Long userUsedCount) {
    int used = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
    int limit = voucher.getUsageLimit() != null ? voucher.getUsageLimit() : 0;
    int remaining = Math.max(0, limit - used);
    VoucherStatus status = computeStatus(voucher, now);
    boolean hasHistory =
        voucher.getId() != null && voucherUsageRepository.existsByVoucher_Id(voucher.getId());

    return VoucherDTO.builder()
        .id(voucher.getId())
        .code(voucher.getCode())
        .name(voucher.getName())
        .description(voucher.getDescription())
        .discountType(voucher.getDiscountType().name())
        .discountValue(voucher.getDiscountValue())
        .minOrderAmount(voucher.getMinOrderAmount())
        .maxDiscountAmount(voucher.getMaxDiscountAmount())
        .usageLimit(limit)
        .perUserLimit(voucher.getPerUserLimit())
        .usedCount(used)
        .remainingCount(remaining)
        .startAt(voucher.getStartAt())
        .endAt(voucher.getEndAt())
        .active(voucher.getActive())
        .status(status.name())
        .hasUsageHistory(hasHistory)
        .userUsedCount(userUsedCount)
        .createdAt(voucher.getCreatedAt())
        .updatedAt(voucher.getUpdatedAt())
        .build();
  }

  private VoucherUsageDTO convertUsageToDTO(VoucherUsage usage) {
    return VoucherUsageDTO.builder()
        .id(usage.getId())
        .voucherId(usage.getVoucher() != null ? usage.getVoucher().getId() : null)
        .voucherCode(usage.getVoucherCode())
        .orderId(usage.getOrder() != null ? usage.getOrder().getId() : null)
        .orderCode(usage.getOrder() != null ? usage.getOrder().getOrderCode() : null)
        .userId(usage.getUser() != null ? usage.getUser().getId() : null)
        .userEmail(usage.getUser() != null ? usage.getUser().getEmail() : null)
        .userFullname(usage.getUser() != null ? usage.getUser().getFullname() : null)
        .discountAmount(usage.getDiscountAmount())
        .status(usage.getStatus() != null ? usage.getStatus().name() : null)
        .createdAt(usage.getCreatedAt())
        .updatedAt(usage.getUpdatedAt())
        .build();
  }

  /**
   * Công thức tính tiền voucher dùng chung giữa preview (/api/vouchers/validate) và tạo đơn hàng.
   * Sử dụng BigDecimal / số nguyên VNĐ, tuyệt đối không dùng float/double.
   */
  public VoucherCalculation calculateDiscount(Voucher voucher, long subtotal, String paymethod) {
    if (subtotal <= 0L) {
      throw new IllegalArgumentException("Không thể áp dụng mã giảm giá cho đơn hàng này");
    }

    long minOrder = voucher.getMinOrderAmount() != null ? voucher.getMinOrderAmount() : 0L;
    if (subtotal < minOrder) {
      throw new IllegalArgumentException(
          "Đơn hàng chưa đủ giá trị tối thiểu " + formatVnd(minOrder));
    }

    long discount;
    if (voucher.getDiscountType() == VoucherDiscountType.PERCENTAGE) {
      BigDecimal raw =
          BigDecimal.valueOf(subtotal)
              .multiply(BigDecimal.valueOf(voucher.getDiscountValue()))
              .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
      discount = raw.longValueExact();
      if (voucher.getMaxDiscountAmount() != null && voucher.getMaxDiscountAmount() > 0L) {
        discount = Math.min(discount, voucher.getMaxDiscountAmount());
      }
    } else {
      discount = voucher.getDiscountValue();
    }

    discount = Math.max(0L, Math.min(discount, subtotal));
    long finalTotal = subtotal - discount;

    if (finalTotal <= 0L) {
      throw new IllegalArgumentException(
          "Không thể áp dụng mã giảm giá cho đơn hàng này (tổng thanh toán phải lớn hơn 0đ)");
    }

    if ("momo".equalsIgnoreCase(paymethod) && finalTotal < MOMO_MIN_PAYABLE_VND) {
      throw new IllegalArgumentException(
          "Không thể áp dụng mã giảm giá cho đơn hàng này (thanh toán MoMo yêu cầu tối thiểu 1.000đ)");
    }

    return new VoucherCalculation(subtotal, discount, finalTotal);
  }

  private VoucherCalculation validateEligibilityAndCalculate(
      Voucher voucher,
      String userId,
      long subtotal,
      String paymethod,
      LocalDateTime now,
      boolean lockingUserUsageRead) {
    if (!Boolean.TRUE.equals(voucher.getActive())) {
      throw new IllegalArgumentException("Mã giảm giá đã bị tạm dừng");
    }
    if (voucher.getStartAt() != null && now.isBefore(voucher.getStartAt())) {
      throw new IllegalArgumentException("Mã giảm giá chưa đến thời gian sử dụng");
    }
    if (voucher.getEndAt() != null && !now.isBefore(voucher.getEndAt())) {
      throw new IllegalArgumentException("Mã giảm giá đã hết hạn");
    }
    int usedCount = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
    int usageLimit = voucher.getUsageLimit() != null ? voucher.getUsageLimit() : 0;
    if (usedCount >= usageLimit) {
      throw new IllegalArgumentException("Mã giảm giá đã hết lượt");
    }
    if (userId != null && !userId.isBlank()) {
      long userUsages =
          lockingUserUsageRead
              ? voucherUsageRepository
                  .findActiveUsagesForUpdate(voucher.getId(), userId, ACTIVE_USAGE_STATUSES)
                  .size()
              : voucherUsageRepository.countByVoucher_IdAndUser_IdAndStatusIn(
                  voucher.getId(), userId, ACTIVE_USAGE_STATUSES);
      int perUserLimit = voucher.getPerUserLimit() != null ? voucher.getPerUserLimit() : 1;
      if (userUsages >= perUserLimit) {
        throw new IllegalArgumentException("Bạn đã sử dụng hết lượt của mã này");
      }
    }
    return calculateDiscount(voucher, subtotal, paymethod);
  }

  // ==================== CUSTOMER APIS ====================

  @Transactional(readOnly = true)
  public List<VoucherDTO> getAvailableVouchers(String optionalUserId) {
    LocalDateTime now = LocalDateTime.now(clock);
    List<Voucher> activeVouchers = voucherRepository.findAllByActiveTrueOrderByEndAtAsc();

    return activeVouchers.stream()
        .filter(v -> computeStatus(v, now) == VoucherStatus.ACTIVE)
        .map(
            v -> {
              Long userUsed = null;
              if (optionalUserId != null && !optionalUserId.isBlank()) {
                userUsed =
                    voucherUsageRepository.countByVoucher_IdAndUser_IdAndStatusIn(
                        v.getId(), optionalUserId, ACTIVE_USAGE_STATUSES);
              }
              return convertToDTO(v, now, userUsed);
            })
        .collect(Collectors.toList());
  }

  @Transactional(readOnly = true)
  public VoucherValidateResponse validateVoucherForCheckout(
      VoucherValidateRequest request, String userId) {
    if (request == null) {
      throw new IllegalArgumentException("Thông tin kiểm tra mã giảm giá không hợp lệ");
    }
    String code = normalizeCode(request.getVoucherCode());
    if (code.isEmpty()) {
      throw new IllegalArgumentException("Vui lòng nhập mã giảm giá");
    }
    if (request.getItems() == null || request.getItems().isEmpty()) {
      throw new IllegalArgumentException("Giỏ hàng của bạn đang trống");
    }

    // Backend tự tính subtotal từ giá bán thực tế trong DB, không tin tưởng giá từ frontend
    Map<String, Integer> mergedQty = new TreeMap<>();
    for (CreateOrderItemRequest item : request.getItems()) {
      if (item == null || item.getProductId() == null || item.getProductId().isBlank()) {
        throw new IllegalArgumentException("Mã sản phẩm không hợp lệ");
      }
      if (item.getQuantity() == null || item.getQuantity() <= 0) {
        throw new IllegalArgumentException("Số lượng sản phẩm phải lớn hơn 0");
      }
      String pid = item.getProductId().trim();
      long totalQty = (long) mergedQty.getOrDefault(pid, 0) + item.getQuantity();
      if (totalQty > CartService.MAX_QUANTITY) {
        throw new IllegalArgumentException(
            "Mỗi sản phẩm chỉ được đặt tối đa " + CartService.MAX_QUANTITY + " đơn vị");
      }
      mergedQty.put(pid, (int) totalQty);
    }

    long subtotal = 0L;
    for (Map.Entry<String, Integer> entry : mergedQty.entrySet()) {
      Product product =
          productRepository
              .findById(entry.getKey())
              .orElseThrow(() -> new EntityNotFoundException("Sản phẩm không tìm thấy"));
      if (!Integer.valueOf(1).equals(product.getStatus())) {
        throw new IllegalStateException(product.getName() + " hiện không kinh doanh");
      }
      long price = product.getPrice() != null ? product.getPrice() : 0L;
      long prodDiscount = product.getDiscount() != null ? product.getDiscount() : 0L;
      long unitEffective = prodDiscount > 0L ? (price - prodDiscount) : price;
      try {
        subtotal = Math.addExact(subtotal, Math.multiplyExact(unitEffective, entry.getValue()));
      } catch (ArithmeticException ex) {
        throw new IllegalArgumentException("Tổng tiền đơn hàng vượt quá giới hạn cho phép");
      }
    }

    Voucher voucher =
        voucherRepository
            .findByCodeIgnoreCase(code)
            .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá không tồn tại"));

    LocalDateTime now = LocalDateTime.now(clock);
    VoucherCalculation calc =
        validateEligibilityAndCalculate(
            voucher, userId, subtotal, request.getPaymethod(), now, false);

    return VoucherValidateResponse.builder()
        .valid(true)
        .voucherCode(voucher.getCode())
        .voucherName(voucher.getName())
        .discountType(voucher.getDiscountType().name())
        .discountValue(voucher.getDiscountValue())
        .maxDiscountAmount(voucher.getMaxDiscountAmount())
        .minOrderAmount(voucher.getMinOrderAmount())
        .subtotal(calc.subtotal())
        .discountAmount(calc.discountAmount())
        .finalTotal(calc.finalTotal())
        .message("Áp dụng mã giảm giá thành công")
        .build();
  }

  // ==================== ORDER / PAYMENT LIFECYCLE (LOCKED) ====================

  /**
   * Khóa bản ghi Voucher (PESSIMISTIC_WRITE), kiểm tra toàn bộ điều kiện (hiệu lực, tổng lượt, giới
   * hạn từng khách hàng, đơn tối thiểu) và tăng usedCount trong cùng transaction tạo đơn. Luôn gọi
   * SAU khi đã khóa Product theo thứ tự productId để tránh deadlock.
   */
  public VoucherRedemptionResult prepareAndLockVoucherForOrder(
      String rawCode, String userId, long subtotal, String paymethod) {
    String code = normalizeCode(rawCode);
    if (code.isEmpty()) {
      return null;
    }

    Voucher voucher =
        voucherRepository
            .findByCodeForUpdate(code)
            .orElseThrow(() -> new IllegalArgumentException("Mã giảm giá không tồn tại"));

    LocalDateTime now = LocalDateTime.now(clock);
    VoucherCalculation calc =
        validateEligibilityAndCalculate(voucher, userId, subtotal, paymethod, now, true);

    voucher.setUsedCount((voucher.getUsedCount() != null ? voucher.getUsedCount() : 0) + 1);
    voucher.setUpdatedAt(now);
    voucherRepository.save(voucher);

    return new VoucherRedemptionResult(
        voucher, calc.subtotal(), calc.discountAmount(), calc.finalTotal());
  }

  public void recordVoucherUsage(
      Voucher voucher,
      User user,
      Order order,
      long discountAmount,
      VoucherUsageStatus initialStatus) {
    LocalDateTime now = LocalDateTime.now(clock);
    VoucherUsage usage =
        VoucherUsage.builder()
            .voucher(voucher)
            .user(user)
            .order(order)
            .voucherCode(voucher.getCode())
            .discountAmount(discountAmount)
            .status(initialStatus)
            .createdAt(now)
            .updatedAt(now)
            .build();
    voucherUsageRepository.save(usage);
  }

  /**
   * Chuyển lượt giữ (RESERVED) sang đã sử dụng (USED) khi thanh toán MoMo được xác nhận qua IPN.
   * Idempotent: nếu đã ở trạng thái USED thì bỏ qua, không tăng usedCount thêm lần nào.
   */
  public void confirmReservedVoucherForOrderLocked(String orderId) {
    VoucherUsage usage = voucherUsageRepository.findByOrder_Id(orderId).orElse(null);
    if (usage == null || usage.getStatus() != VoucherUsageStatus.RESERVED) {
      return;
    }
    usage.setStatus(VoucherUsageStatus.USED);
    usage.setUpdatedAt(LocalDateTime.now(clock));
    voucherUsageRepository.save(usage);
  }

  /**
   * Giải phóng (RELEASED) hoặc hoàn lượt (REFUNDED) đúng một lần khi hủy đơn hợp lệ hoặc hết hạn
   * thanh toán. Idempotent tuyệt đối: không bao giờ trừ usedCount hai lần nếu gọi lặp.
   */
  public void releaseOrRefundVoucherForOrderLocked(
      String orderId, VoucherUsageStatus targetStatus) {
    if (targetStatus != VoucherUsageStatus.RELEASED
        && targetStatus != VoucherUsageStatus.REFUNDED) {
      throw new IllegalArgumentException("Trạng thái hoàn lượt voucher không hợp lệ");
    }

    VoucherUsage usage = voucherUsageRepository.findByOrder_Id(orderId).orElse(null);
    if (usage == null) {
      return;
    }

    // Chỉ hoàn/giải phóng khi đang ở trạng thái còn chiếm lượt (RESERVED hoặc USED)
    boolean canRelease =
        targetStatus == VoucherUsageStatus.RELEASED
            && usage.getStatus() == VoucherUsageStatus.RESERVED;
    boolean canRefund =
        targetStatus == VoucherUsageStatus.REFUNDED
            && (usage.getStatus() == VoucherUsageStatus.USED
                || usage.getStatus() == VoucherUsageStatus.RESERVED);
    if (!canRelease && !canRefund) {
      return;
    }

    LocalDateTime now = LocalDateTime.now(clock);
    Voucher lockedVoucher =
        voucherRepository.findByIdForUpdate(usage.getVoucher().getId()).orElse(null);
    if (lockedVoucher != null) {
      int currentUsed = lockedVoucher.getUsedCount() != null ? lockedVoucher.getUsedCount() : 0;
      lockedVoucher.setUsedCount(Math.max(0, currentUsed - 1));
      lockedVoucher.setUpdatedAt(now);
      voucherRepository.save(lockedVoucher);
    }

    usage.setStatus(targetStatus);
    usage.setUpdatedAt(now);
    voucherUsageRepository.save(usage);
  }

  /**
   * Dùng riêng khi dọn đơn MoMo quá hạn chưa thanh toán (status=-1) chuẩn bị xóa khỏi bảng orders:
   * giải phóng lượt giữ RESERVED (nếu còn) rồi xóa bản ghi voucher_usages tương ứng để không vi
   * phạm khóa ngoại trên cả H2 và MySQL.
   */
  public void releaseAndDeleteUsageForExpiredOrderLocked(String orderId) {
    VoucherUsage usage = voucherUsageRepository.findByOrder_Id(orderId).orElse(null);
    if (usage == null) {
      return;
    }
    if (usage.getStatus() == VoucherUsageStatus.RESERVED) {
      LocalDateTime now = LocalDateTime.now(clock);
      Voucher lockedVoucher =
          voucherRepository.findByIdForUpdate(usage.getVoucher().getId()).orElse(null);
      if (lockedVoucher != null) {
        int currentUsed = lockedVoucher.getUsedCount() != null ? lockedVoucher.getUsedCount() : 0;
        lockedVoucher.setUsedCount(Math.max(0, currentUsed - 1));
        lockedVoucher.setUpdatedAt(now);
        voucherRepository.save(lockedVoucher);
      }
    }
    voucherUsageRepository.delete(usage);
    voucherUsageRepository.flush();
  }

  // ==================== ADMIN APIS ====================

  @Transactional(readOnly = true)
  public Page<VoucherDTO> getAdminVouchers(
      int page, int limit, String q, String status, String discountType) {
    int safePage = Math.max(page, 1);
    int safeLimit = Math.min(Math.max(limit, 1), 100);
    Pageable pageable = PageRequest.of(safePage - 1, safeLimit, Sort.by("createdAt").descending());

    String keyword = (q != null && !q.trim().isEmpty()) ? q.trim() : null;
    String normalizedStatus = null;
    if (status != null && !status.trim().isEmpty()) {
      try {
        normalizedStatus = VoucherStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)).name();
      } catch (IllegalArgumentException ex) {
        throw new IllegalArgumentException("Trạng thái lọc voucher không hợp lệ");
      }
    }

    VoucherDiscountType parsedType = null;
    if (discountType != null && !discountType.trim().isEmpty()) {
      try {
        parsedType = VoucherDiscountType.valueOf(discountType.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ex) {
        throw new IllegalArgumentException("Loại giảm giá không hợp lệ");
      }
    }

    LocalDateTime now = LocalDateTime.now(clock);
    Page<Voucher> pageResult =
        voucherRepository.findAdminVouchers(keyword, normalizedStatus, parsedType, now, pageable);
    return pageResult.map(v -> convertToDTO(v, now, null));
  }

  @Transactional(readOnly = true)
  public VoucherDTO getAdminVoucherById(String id) {
    Voucher voucher =
        voucherRepository
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Mã giảm giá không tồn tại"));
    return convertToDTO(voucher, LocalDateTime.now(clock), null);
  }

  private VoucherDiscountType validateAndParseRequestFields(VoucherRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Thông tin mã giảm giá không hợp lệ");
    }

    String code = normalizeCode(request.getCode());
    if (!CODE_PATTERN.matcher(code).matches()) {
      throw new IllegalArgumentException(
          "Mã giảm giá phải dài 3–50 ký tự, chỉ gồm chữ cái không dấu, số, gạch dưới hoặc gạch nối");
    }

    String name = request.getName() != null ? request.getName().trim() : "";
    if (name.isEmpty() || name.length() > 120) {
      throw new IllegalArgumentException("Tên chương trình không được trống và tối đa 120 ký tự");
    }

    VoucherDiscountType type;
    try {
      type =
          VoucherDiscountType.valueOf(
              request.getDiscountType() != null
                  ? request.getDiscountType().trim().toUpperCase(Locale.ROOT)
                  : "");
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException(
          "Loại giảm giá không hợp lệ (chỉ hỗ trợ PERCENTAGE hoặc FIXED_AMOUNT)");
    }

    if (request.getDiscountValue() == null || request.getDiscountValue() <= 0L) {
      throw new IllegalArgumentException("Giá trị giảm phải lớn hơn 0");
    }

    if (type == VoucherDiscountType.PERCENTAGE) {
      if (request.getDiscountValue() < 1L || request.getDiscountValue() > 100L) {
        throw new IllegalArgumentException("Phần trăm giảm giá phải nằm trong khoảng 1 đến 100");
      }
      if (request.getMaxDiscountAmount() != null && request.getMaxDiscountAmount() <= 0L) {
        throw new IllegalArgumentException("Mức giảm tối đa phải lớn hơn 0");
      }
    }

    long minOrder = request.getMinOrderAmount() != null ? request.getMinOrderAmount() : 0L;
    if (minOrder < 0L) {
      throw new IllegalArgumentException("Giá trị đơn hàng tối thiểu không được âm");
    }

    if (request.getUsageLimit() == null || request.getUsageLimit() < 1) {
      throw new IllegalArgumentException("Tổng số lượt sử dụng tối đa phải từ 1 trở lên");
    }

    int perUserLimit = request.getPerUserLimit() != null ? request.getPerUserLimit() : 1;
    if (perUserLimit < 1 || perUserLimit > request.getUsageLimit()) {
      throw new IllegalArgumentException(
          "Giới hạn mỗi khách hàng phải từ 1 và không vượt quá tổng lượt sử dụng");
    }

    if (request.getStartAt() == null || request.getEndAt() == null) {
      throw new IllegalArgumentException("Vui lòng nhập đầy đủ thời gian bắt đầu và kết thúc");
    }
    if (!request.getEndAt().isAfter(request.getStartAt())) {
      throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu");
    }

    return type;
  }

  @Transactional
  public VoucherDTO createVoucher(VoucherRequest request) {
    VoucherDiscountType type = validateAndParseRequestFields(request);
    String normalizedCode = normalizeCode(request.getCode());

    if (voucherRepository.existsByCodeIgnoreCase(normalizedCode)) {
      throw new IllegalStateException("Mã giảm giá " + normalizedCode + " đã tồn tại");
    }

    LocalDateTime now = LocalDateTime.now(clock);
    Voucher voucher =
        Voucher.builder()
            .code(normalizedCode)
            .name(request.getName().trim())
            .description(request.getDescription() != null ? request.getDescription().trim() : null)
            .discountType(type)
            .discountValue(request.getDiscountValue())
            .minOrderAmount(request.getMinOrderAmount() != null ? request.getMinOrderAmount() : 0L)
            .maxDiscountAmount(
                type == VoucherDiscountType.PERCENTAGE ? request.getMaxDiscountAmount() : null)
            .usageLimit(request.getUsageLimit())
            .perUserLimit(request.getPerUserLimit() != null ? request.getPerUserLimit() : 1)
            .usedCount(0)
            .startAt(request.getStartAt())
            .endAt(request.getEndAt())
            .active(request.getActive() != null ? request.getActive() : Boolean.TRUE)
            .createdAt(now)
            .updatedAt(now)
            .build();

    Voucher saved = voucherRepository.save(voucher);
    return convertToDTO(saved, now, null);
  }

  @Transactional
  public VoucherDTO updateVoucher(String id, VoucherRequest request) {
    Voucher voucher =
        voucherRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Mã giảm giá không tồn tại"));

    VoucherDiscountType type = validateAndParseRequestFields(request);
    String normalizedCode = normalizeCode(request.getCode());

    boolean hasHistory = voucherUsageRepository.existsByVoucher_Id(id);
    if (hasHistory) {
      if (!voucher.getCode().equalsIgnoreCase(normalizedCode)) {
        throw new IllegalStateException(
            "Không thể đổi mã giảm giá khi voucher đã phát sinh lịch sử sử dụng");
      }
      if (voucher.getDiscountType() != type
          || !voucher.getDiscountValue().equals(request.getDiscountValue())) {
        throw new IllegalStateException(
            "Không thể thay đổi loại hoặc mức giảm giá của voucher đã phát sinh đơn hàng");
      }
    } else if (voucherRepository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
      throw new IllegalStateException("Mã giảm giá " + normalizedCode + " đã tồn tại");
    }

    int usedCount = voucher.getUsedCount() != null ? voucher.getUsedCount() : 0;
    if (request.getUsageLimit() < usedCount) {
      throw new IllegalArgumentException(
          "Tổng lượt sử dụng tối đa không được nhỏ hơn số lượt đã sử dụng hoặc đang giữ ("
              + usedCount
              + ")");
    }

    int newPerUserLimit = request.getPerUserLimit() != null ? request.getPerUserLimit() : 1;
    if (hasHistory) {
      long maxUserUsed = 0L;
      for (Object[] row :
          voucherUsageRepository.countActiveUsageByUserForVoucher(id, ACTIVE_USAGE_STATUSES)) {
        long cnt = ((Number) row[1]).longValue();
        if (cnt > maxUserUsed) {
          maxUserUsed = cnt;
        }
      }
      if (newPerUserLimit < maxUserUsed) {
        throw new IllegalArgumentException(
            "Giới hạn mỗi khách hàng không được nhỏ hơn số lượt cao nhất khách đã dùng ("
                + maxUserUsed
                + ")");
      }
    }

    LocalDateTime now = LocalDateTime.now(clock);
    voucher.setCode(normalizedCode);
    voucher.setName(request.getName().trim());
    voucher.setDescription(
        request.getDescription() != null ? request.getDescription().trim() : null);
    voucher.setDiscountType(type);
    voucher.setDiscountValue(request.getDiscountValue());
    voucher.setMinOrderAmount(
        request.getMinOrderAmount() != null ? request.getMinOrderAmount() : 0L);
    voucher.setMaxDiscountAmount(
        type == VoucherDiscountType.PERCENTAGE ? request.getMaxDiscountAmount() : null);
    voucher.setUsageLimit(request.getUsageLimit());
    voucher.setPerUserLimit(newPerUserLimit);
    voucher.setStartAt(request.getStartAt());
    voucher.setEndAt(request.getEndAt());
    if (request.getActive() != null) {
      voucher.setActive(request.getActive());
    }
    voucher.setUpdatedAt(now);

    Voucher saved = voucherRepository.save(voucher);
    return convertToDTO(saved, now, null);
  }

  @Transactional
  public VoucherDTO updateVoucherStatus(String id, Boolean active) {
    if (active == null) {
      throw new IllegalArgumentException("Trạng thái bật/tắt không hợp lệ");
    }
    Voucher voucher =
        voucherRepository
            .findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Mã giảm giá không tồn tại"));
    LocalDateTime now = LocalDateTime.now(clock);
    voucher.setActive(active);
    voucher.setUpdatedAt(now);
    Voucher saved = voucherRepository.save(voucher);
    return convertToDTO(saved, now, null);
  }

  @Transactional(readOnly = true)
  public Page<VoucherUsageDTO> getVoucherUsages(String voucherId, int page, int limit) {
    if (!voucherRepository.existsById(voucherId)) {
      throw new EntityNotFoundException("Mã giảm giá không tồn tại");
    }
    int safePage = Math.max(page, 1);
    int safeLimit = Math.min(Math.max(limit, 1), 100);
    Pageable pageable = PageRequest.of(safePage - 1, safeLimit);
    return voucherUsageRepository
        .findByVoucher_IdOrderByCreatedAtDesc(voucherId, pageable)
        .map(this::convertUsageToDTO);
  }
}
