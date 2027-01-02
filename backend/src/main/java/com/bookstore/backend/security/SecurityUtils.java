package com.bookstore.backend.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

  private SecurityUtils() {}

  public static Authentication requireAuthentication() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
      throw new AuthenticationCredentialsNotFoundException("Vui lòng đăng nhập để tiếp tục");
    }
    return auth;
  }

  public static String requireCurrentUserId() {
    Authentication auth = requireAuthentication();
    if (auth.getPrincipal() instanceof AuthenticatedUser user) {
      return user.getId();
    }
    return auth.getName();
  }

  public static String getCurrentUserIdOrNull() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
      return null;
    }
    if (auth.getPrincipal() instanceof AuthenticatedUser user) {
      return user.getId();
    }
    return auth.getName();
  }

  public static boolean hasRole(UserRole role) {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated()) {
      return false;
    }
    String expected = role.getAuthority();
    for (GrantedAuthority authority : auth.getAuthorities()) {
      if (expected.equals(authority.getAuthority())) {
        return true;
      }
    }
    return false;
  }

  public static void requireCurrentUserMatches(String targetUserId) {
    String currentUserId = requireCurrentUserId();
    if (targetUserId == null || !currentUserId.equals(targetUserId)) {
      throw new AccessDeniedException(
          "Bạn không có quyền thao tác trên dữ liệu của tài khoản khác");
    }
  }

  public static void requireOwnerOrRoles(String ownerUserId, UserRole... allowedRoles) {
    String currentUserId = requireCurrentUserId();
    for (UserRole role : allowedRoles) {
      if (hasRole(role)) {
        return;
      }
    }
    if (ownerUserId == null || !currentUserId.equals(ownerUserId)) {
      throw new AccessDeniedException("Bạn không có quyền truy cập tài nguyên này");
    }
  }
}
