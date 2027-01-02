package com.bookstore.backend.repository;

import com.bookstore.backend.entities.VoucherUsage;
import com.bookstore.backend.entities.VoucherUsageStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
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
public interface VoucherUsageRepository extends JpaRepository<VoucherUsage, String> {

  long countByVoucher_IdAndUser_IdAndStatusIn(
      String voucherId, String userId, Collection<VoucherUsageStatus> statuses);

  // Locking current-read để tránh đọc MVCC snapshot cũ trong InnoDB REPEATABLE READ khi 1 khách
  // gửi nhiều request đặt hàng đồng thời cùng lúc
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      "SELECT vu FROM VoucherUsage vu "
          + "WHERE vu.voucher.id = :voucherId AND vu.user.id = :userId AND vu.status IN :statuses")
  List<VoucherUsage> findActiveUsagesForUpdate(
      @Param("voucherId") String voucherId,
      @Param("userId") String userId,
      @Param("statuses") Collection<VoucherUsageStatus> statuses);

  boolean existsByVoucher_Id(String voucherId);

  Optional<VoucherUsage> findByOrder_Id(String orderId);

  Page<VoucherUsage> findByVoucher_IdOrderByCreatedAtDesc(String voucherId, Pageable pageable);

  @Query(
      "SELECT vu.user.id, COUNT(vu) FROM VoucherUsage vu "
          + "WHERE vu.voucher.id = :voucherId AND vu.status IN :statuses "
          + "GROUP BY vu.user.id")
  List<Object[]> countActiveUsageByUserForVoucher(
      @Param("voucherId") String voucherId,
      @Param("statuses") Collection<VoucherUsageStatus> statuses);
}
