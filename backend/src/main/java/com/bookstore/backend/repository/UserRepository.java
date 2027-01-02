package com.bookstore.backend.repository;

import com.bookstore.backend.entities.User;
import jakarta.persistence.LockModeType;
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
public interface UserRepository extends JpaRepository<User, String> {
  Optional<User> findByEmail(String email);

  long countByRoleAndStatus(Integer role, Integer status);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT u FROM User u WHERE u.role = :role AND u.status = :status ORDER BY u.id ASC")
  List<User> findByRoleAndStatusOrderByIdAscForUpdate(
      @Param("role") Integer role, @Param("status") Integer status);

  @Query(
      "SELECT u FROM User u WHERE u.role IN :roles"
          + " AND (:status IS NULL OR u.status = :status)"
          + " AND (:q IS NULL OR LOWER(u.fullname) LIKE LOWER(CONCAT('%', :q, '%'))"
          + " OR LOWER(u.email) LIKE LOWER(CONCAT('%', :q, '%')))")
  Page<User> searchByRolesAndFilters(
      @Param("roles") List<Integer> roles,
      @Param("status") Integer status,
      @Param("q") String q,
      Pageable pageable);

  // Giữ tương thích các derived query hiện có
  Page<User> findByRoleIn(List<Integer> roles, Pageable pageable);

  Page<User> findByEmailContainingIgnoreCaseAndRoleIn(
      String email, List<Integer> roles, Pageable pageable);

  Page<User> findByRoleInAndStatus(List<Integer> roles, Integer status, Pageable pageable);

  Page<User> findByEmailContainingIgnoreCaseAndRoleInAndStatus(
      String email, List<Integer> roles, Integer status, Pageable pageable);
}
