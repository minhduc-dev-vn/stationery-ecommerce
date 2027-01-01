package com.bookstore.backend.security;

import com.bookstore.backend.entities.User;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class AuthenticatedUser implements UserDetails {

  private final String id;
  private final String email;
  private final String fullname;
  private final UserRole role;
  private final int status;

  public AuthenticatedUser(String id, String email, String fullname, UserRole role, int status) {
    this.id = id;
    this.email = email;
    this.fullname = fullname;
    this.role = role;
    this.status = status;
  }

  public static AuthenticatedUser fromEntity(User user) {
    return new AuthenticatedUser(
        user.getId(),
        user.getEmail(),
        user.getFullname(),
        UserRole.fromCode(user.getRole()),
        user.getStatus() != null ? user.getStatus() : 0);
  }

  public String getId() {
    return id;
  }

  public String getEmail() {
    return email;
  }

  public String getFullname() {
    return fullname;
  }

  public UserRole getRole() {
    return role;
  }

  public int getRoleCode() {
    return role.getCode();
  }

  public int getStatus() {
    return status;
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return List.of(new SimpleGrantedAuthority(role.getAuthority()));
  }

  @Override
  public String getPassword() {
    return null;
  }

  @Override
  public String getUsername() {
    return id;
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return status == 1;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return status == 1;
  }
}
