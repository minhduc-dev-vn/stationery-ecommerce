package com.bookstore.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bookstore.backend.dto.CreateOrderItemRequest;
import com.bookstore.backend.dto.VoucherDTO;
import com.bookstore.backend.dto.VoucherRequest;
import com.bookstore.backend.dto.VoucherValidateRequest;
import com.bookstore.backend.dto.VoucherValidateResponse;
import com.bookstore.backend.entities.Product;
import com.bookstore.backend.entities.Voucher;
import com.bookstore.backend.entities.VoucherDiscountType;
import com.bookstore.backend.entities.VoucherUsage;
import com.bookstore.backend.entities.VoucherUsageStatus;
import com.bookstore.backend.repository.ProductRepository;
import com.bookstore.backend.repository.VoucherRepository;
import com.bookstore.backend.repository.VoucherUsageRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VoucherServiceTest {

  private static final Instant FIXED_INSTANT = Instant.parse("2027-06-15T03:00:00Z"); // 10:00 VN
  private static final LocalDateTime NOW_VN = LocalDateTime.of(2027, 6, 15, 10, 0);

  @Mock private VoucherRepository voucherRepository;
  @Mock private VoucherUsageRepository voucherUsageRepository;
  @Mock private ProductRepository productRepository;

  @InjectMocks private VoucherService voucherService;

  @BeforeEach
  void setUp() {
    voucherService.setClock(Clock.fixed(FIXED_INSTANT, VoucherService.VIETNAM_ZONE));
  }

  private Voucher activePercentVoucher(long pct, long minOrder, Long maxDisc) {
    return Voucher.builder()
        .id("v-pct")
        .code("GOCBUT10")
        .name("Ưu đãi 10%")
        .discountType(VoucherDiscountType.PERCENTAGE)
        .discountValue(pct)
        .minOrderAmount(minOrder)
        .maxDiscountAmount(maxDisc)
        .usageLimit(100)
        .perUserLimit(1)
        .usedCount(0)
        .startAt(NOW_VN.minusDays(1))
        .endAt(NOW_VN.plusDays(30))
        .active(true)
        .build();
  }

  private Voucher activeFixedVoucher(long amount, long minOrder) {
    return Voucher.builder()
        .id("v-fix")
        .code("TIETKIEM30")
        .name("Giảm cố định")
        .discountType(VoucherDiscountType.FIXED_AMOUNT)
        .discountValue(amount)
        .minOrderAmount(minOrder)
        .usageLimit(50)
        .perUserLimit(2)
        .usedCount(0)
        .startAt(NOW_VN.minusDays(1))
        .endAt(NOW_VN.plusDays(30))
        .active(true)
        .build();
  }

  // Cases 05, 06, 07, 09: Công thức tính tiền chuẩn (Ví dụ 1, 2, 3, đúng mức tối thiểu)
  @ParameterizedTest
  @CsvSource({
    "PERCENTAGE, 10, 100000, 50000, 300000, 30000, 270000", // Ví dụ 1
    "PERCENTAGE, 10, 100000, 50000, 800000, 50000, 750000", // Ví dụ 2 (chạm trần tối đa)
    "FIXED_AMOUNT, 30000, 250000, , 250000, 30000, 220000", // Ví dụ 3 (đúng mức tối thiểu)
    "PERCENTAGE, 10, 100000, 50000, 100000, 10000, 90000" // Đúng mức tối thiểu 100k
  })
  void calculateDiscount_mandatoryExamples_exactVndMath(
      String type,
      long value,
      long minOrder,
      Long maxDisc,
      long subtotal,
      long expectedDiscount,
      long expectedFinal) {
    Voucher v =
        Voucher.builder()
            .discountType(VoucherDiscountType.valueOf(type))
            .discountValue(value)
            .minOrderAmount(minOrder)
            .maxDiscountAmount(maxDisc)
            .build();

    VoucherService.VoucherCalculation calc = voucherService.calculateDiscount(v, subtotal, "cod");

    assertEquals(subtotal, calc.subtotal());
    assertEquals(expectedDiscount, calc.discountAmount());
    assertEquals(expectedFinal, calc.finalTotal());
  }

  // Case 08: Dưới mức tối thiểu (Ví dụ 4: 99.000đ < 100.000đ)
  @Test
  void calculateDiscount_belowMinOrder_throwsBadRequest() {
    Voucher v = activePercentVoucher(10, 100_000L, 50_000L);
    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> voucherService.calculateDiscount(v, 99_000L, "cod"));
    assertTrue(ex.getMessage().contains("Đơn hàng chưa đủ giá trị tối thiểu"));
  }

  // Case 18 & Case 15: Ví dụ 5 (giá gốc 100k, giảm SP 20k -> 80k x 3 = 240k, voucher 10% = 24k ->
  // 216k) và validate không làm mất lượt
  @Test
  void validateVoucher_calculatesOnEffectiveProductPriceAndDoesNotConsumeUsage() {
    Product prod =
        Product.builder()
            .id("p1")
            .name("Sổ bìa da")
            .price(100_000L)
            .discount(20_000L)
            .stock(20)
            .status(1)
            .build();
    Voucher v = activePercentVoucher(10, 100_000L, 50_000L);

    when(productRepository.findById("p1")).thenReturn(Optional.of(prod));
    when(voucherRepository.findByCodeIgnoreCase("GOCBUT10")).thenReturn(Optional.of(v));
    when(voucherUsageRepository.countByVoucher_IdAndUser_IdAndStatusIn(
            eq("v-pct"), eq("u1"), any()))
        .thenReturn(0L);

    VoucherValidateRequest req =
        VoucherValidateRequest.builder()
            .voucherCode("  gocbut10 ")
            .paymethod("cod")
            .items(List.of(CreateOrderItemRequest.builder().productId("p1").quantity(3).build()))
            .build();

    VoucherValidateResponse res = voucherService.validateVoucherForCheckout(req, "u1");

    assertTrue(res.getValid());
    assertEquals(240_000L, res.getSubtotal());
    assertEquals(24_000L, res.getDiscountAmount());
    assertEquals(216_000L, res.getFinalTotal());
    assertEquals(0, v.getUsedCount());
    verify(voucherRepository, never()).save(any());
    verify(voucherUsageRepository, never()).save(any());
  }

  // Case 32: Không cho tổng thanh toán <= 0đ hoặc MoMo < 1.000đ
  @Test
  void calculateDiscount_zeroOrBelowMomoMin_rejected() {
    Voucher fullFixed = activeFixedVoucher(50_000L, 0L);
    assertThrows(
        IllegalArgumentException.class,
        () -> voucherService.calculateDiscount(fullFixed, 50_000L, "cod"));
    assertThrows(
        IllegalArgumentException.class,
        () -> voucherService.calculateDiscount(fullFixed, 30_000L, "cod"));
    assertThrows(
        IllegalArgumentException.class,
        () -> voucherService.calculateDiscount(fullFixed, 50_500L, "momo"));
  }

  // Cases 01, 02, 03, 04: Tạo voucher hợp lệ, chặn mã trùng sau chuẩn hóa, chặn % sai, chặn ngày
  // kết thúc <= bắt đầu
  @Test
  void createVoucher_validNormalizesCodeToUppercase() {
    VoucherRequest req =
        VoucherRequest.builder()
            .code("  tuutruong20 ")
            .name("Chào mùa tựu trường")
            .discountType("PERCENTAGE")
            .discountValue(20L)
            .minOrderAmount(200_000L)
            .maxDiscountAmount(100_000L)
            .usageLimit(100)
            .perUserLimit(1)
            .startAt(NOW_VN.minusDays(1))
            .endAt(NOW_VN.plusDays(30))
            .active(true)
            .build();

    when(voucherRepository.existsByCodeIgnoreCase("TUUTRUONG20")).thenReturn(false);
    when(voucherRepository.save(any(Voucher.class)))
        .thenAnswer(
            inv -> {
              Voucher saved = inv.getArgument(0);
              saved.setId("v-new");
              return saved;
            });
    when(voucherUsageRepository.existsByVoucher_Id("v-new")).thenReturn(false);

    VoucherDTO dto = voucherService.createVoucher(req);
    assertEquals("TUUTRUONG20", dto.getCode());
    assertEquals("ACTIVE", dto.getStatus());
    assertEquals(100, dto.getRemainingCount());
  }

  @Test
  void createVoucher_duplicateNormalizedCode_throwsConflict() {
    VoucherRequest req =
        VoucherRequest.builder()
            .code(" gocbut10 ")
            .name("Trùng mã")
            .discountType("PERCENTAGE")
            .discountValue(10L)
            .minOrderAmount(0L)
            .usageLimit(10)
            .perUserLimit(1)
            .startAt(NOW_VN)
            .endAt(NOW_VN.plusDays(1))
            .build();
    when(voucherRepository.existsByCodeIgnoreCase("GOCBUT10")).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> voucherService.createVoucher(req));
  }

  @ParameterizedTest
  @ValueSource(longs = {0L, -5L, 101L})
  void createVoucher_invalidPercentage_throwsBadRequest(long pct) {
    VoucherRequest req =
        VoucherRequest.builder()
            .code("BADPCT")
            .name("Bad")
            .discountType("PERCENTAGE")
            .discountValue(pct)
            .minOrderAmount(0L)
            .usageLimit(10)
            .perUserLimit(1)
            .startAt(NOW_VN)
            .endAt(NOW_VN.plusDays(1))
            .build();

    assertThrows(IllegalArgumentException.class, () -> voucherService.createVoucher(req));
  }

  @Test
  void createVoucher_endBeforeOrEqualStart_throwsBadRequest() {
    VoucherRequest req =
        VoucherRequest.builder()
            .code("BADDATE")
            .name("Bad Date")
            .discountType("FIXED_AMOUNT")
            .discountValue(10_000L)
            .minOrderAmount(0L)
            .usageLimit(10)
            .perUserLimit(1)
            .startAt(NOW_VN.plusDays(5))
            .endAt(NOW_VN.plusDays(5))
            .build();

    assertThrows(IllegalArgumentException.class, () -> voucherService.createVoucher(req));
  }

  // Cases 10, 11, 12, 13, 14: Hết hạn, chưa bắt đầu, tạm dừng, hết lượt, vượt lượt khách hàng
  @Test
  void prepareAndLockVoucher_rejectsExpiredUpcomingPausedExhaustedAndUserLimit() {
    // Expired
    Voucher expired = activePercentVoucher(10, 0, null);
    expired.setEndAt(NOW_VN); // endAt <= now -> expired
    when(voucherRepository.findByCodeForUpdate("EXP")).thenReturn(Optional.of(expired));
    assertTrue(
        assertThrows(
                IllegalArgumentException.class,
                () -> voucherService.prepareAndLockVoucherForOrder("EXP", "u1", 100_000L, "cod"))
            .getMessage()
            .contains("hết hạn"));

    // Upcoming
    Voucher upcoming = activePercentVoucher(10, 0, null);
    upcoming.setStartAt(NOW_VN.plusHours(1));
    when(voucherRepository.findByCodeForUpdate("UPC")).thenReturn(Optional.of(upcoming));
    assertTrue(
        assertThrows(
                IllegalArgumentException.class,
                () -> voucherService.prepareAndLockVoucherForOrder("UPC", "u1", 100_000L, "cod"))
            .getMessage()
            .contains("chưa đến thời gian"));

    // Paused
    Voucher paused = activePercentVoucher(10, 0, null);
    paused.setActive(false);
    when(voucherRepository.findByCodeForUpdate("PAU")).thenReturn(Optional.of(paused));
    assertTrue(
        assertThrows(
                IllegalArgumentException.class,
                () -> voucherService.prepareAndLockVoucherForOrder("PAU", "u1", 100_000L, "cod"))
            .getMessage()
            .contains("tạm dừng"));

    // Exhausted
    Voucher exhausted = activePercentVoucher(10, 0, null);
    exhausted.setUsageLimit(5);
    exhausted.setUsedCount(5);
    when(voucherRepository.findByCodeForUpdate("EXH")).thenReturn(Optional.of(exhausted));
    assertTrue(
        assertThrows(
                IllegalArgumentException.class,
                () -> voucherService.prepareAndLockVoucherForOrder("EXH", "u1", 100_000L, "cod"))
            .getMessage()
            .contains("hết lượt"));

    // Per-user limit exceeded
    Voucher userLimited = activePercentVoucher(10, 0, null);
    when(voucherRepository.findByCodeForUpdate("ULIM")).thenReturn(Optional.of(userLimited));
    when(voucherUsageRepository.findActiveUsagesForUpdate(eq("v-pct"), eq("u1"), any()))
        .thenReturn(List.of(VoucherUsage.builder().id("existing").build()));
    assertTrue(
        assertThrows(
                IllegalArgumentException.class,
                () -> voucherService.prepareAndLockVoucherForOrder("ULIM", "u1", 100_000L, "cod"))
            .getMessage()
            .contains("sử dụng hết lượt"));
  }

  // Case 22: Hoàn/giải phóng lượt idempotent — gọi lặp không trừ usedCount lần 2
  @Test
  void releaseOrRefundVoucher_calledTwice_onlyDecrementsOnce() {
    Voucher v = activePercentVoucher(10, 0, null);
    v.setUsedCount(3);
    VoucherUsage usage =
        VoucherUsage.builder()
            .id("vu1")
            .voucher(v)
            .voucherCode(v.getCode())
            .discountAmount(10_000L)
            .status(VoucherUsageStatus.USED)
            .build();

    when(voucherUsageRepository.findByOrder_Id("ord-1")).thenReturn(Optional.of(usage));
    when(voucherRepository.findByIdForUpdate("v-pct")).thenReturn(Optional.of(v));

    voucherService.releaseOrRefundVoucherForOrderLocked("ord-1", VoucherUsageStatus.REFUNDED);
    assertEquals(2, v.getUsedCount());
    assertEquals(VoucherUsageStatus.REFUNDED, usage.getStatus());

    // Lần gọi thứ 2 phải bỏ qua hoàn toàn
    voucherService.releaseOrRefundVoucherForOrderLocked("ord-1", VoucherUsageStatus.REFUNDED);
    assertEquals(2, v.getUsedCount());
  }
}
