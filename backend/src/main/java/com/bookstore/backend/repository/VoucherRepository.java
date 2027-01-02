package com.bookstore.backend.repository;

import com.bookstore.backend.entities.Voucher;
import com.bookstore.backend.entities.VoucherDiscountType;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface VoucherRepository extends JpaRepository<Voucher, String> {

  Optional<Voucher> findByCodeIgnoreCase(String code);

  boolean existsByCodeIgnoreCase(String code);

  boolean existsByCodeIgnoreCaseAndIdNot(String code, String id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT v FROM Voucher v WHERE UPPER(v.code) = UPPER(:code)")
  Optional<Voucher> findByCodeForUpdate(@Param("code") String code);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT v FROM Voucher v WHERE v.id = :id")
  Optional<Voucher> findByIdForUpdate(@Param("id") String id);

  List<Voucher> findAllByActiveTrueOrderByEndAtAsc();

  @Query(
      """
      SELECT v FROM Voucher v
      WHERE (:q IS NULL OR LOWER(v.code) LIKE LOWER(CONCAT('%', :q, '%'))
             OR LOWER(v.name) LIKE LOWER(CONCAT('%', :q, '%')))
        AND (:discountType IS NULL OR v.discountType = :discountType)
        AND (:status IS NULL
             OR (:status = 'PAUSED' AND v.active = false)
             OR (:status = 'UPCOMING' AND v.active = true AND v.startAt > :now)
             OR (:status = 'EXPIRED' AND v.active = true AND v.endAt <= :now)
             OR (:status = 'EXHAUSTED' AND v.active = true AND v.startAt <= :now AND v.endAt > :now AND v.usedCount >= v.usageLimit)
             OR (:status = 'ACTIVE' AND v.active = true AND v.startAt <= :now AND v.endAt > :now AND v.usedCount < v.usageLimit))
      """)
  Page<Voucher> findAdminVouchers(
      @Param("q") String q,
      @Param("status") String status,
      @Param("discountType") VoucherDiscountType discountType,
      @Param("now") LocalDateTime now,
      Pageable pageable);
}
