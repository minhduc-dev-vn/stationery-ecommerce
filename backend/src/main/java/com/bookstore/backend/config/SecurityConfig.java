package com.bookstore.backend.config;

import com.bookstore.backend.repository.UserRepository;
import com.bookstore.backend.security.JwtAuthenticationFilter;
import com.bookstore.backend.security.RestAccessDeniedHandler;
import com.bookstore.backend.security.RestAuthenticationEntryPoint;
import com.bookstore.backend.security.UserRole;
import com.bookstore.backend.utils.JwtUtils;
import jakarta.servlet.DispatcherType;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

  @Value("${frontend.url:http://localhost:5173}")
  private String frontendUrl;

  @Value("${app.cors.allowed-origins:}")
  private String corsAllowedOrigins;

  private final JwtUtils jwtUtils;
  private final UserRepository userRepository;
  private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;
  private final RestAccessDeniedHandler restAccessDeniedHandler;

  public SecurityConfig(
      JwtUtils jwtUtils,
      UserRepository userRepository,
      RestAuthenticationEntryPoint restAuthenticationEntryPoint,
      RestAccessDeniedHandler restAccessDeniedHandler) {
    this.jwtUtils = jwtUtils;
    this.userRepository = userRepository;
    this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
    this.restAccessDeniedHandler = restAccessDeniedHandler;
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    String admin = UserRole.ADMIN.name();
    String sales = UserRole.SALES_STAFF.name();
    String warehouse = UserRole.WAREHOUSE_STAFF.name();
    String customer = UserRole.CUSTOMER.name();

    http
        // Stateless Bearer JWT: backend không đọc token từ cookie nên tắt CSRF session token
        .csrf(csrf -> csrf.disable())
        .cors(Customizer.withDefaults())
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(
            ex ->
                ex.authenticationEntryPoint(restAuthenticationEntryPoint)
                    .accessDeniedHandler(restAccessDeniedHandler))
        .authorizeHttpRequests(
            auth ->
                auth.dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers(HttpMethod.OPTIONS, "/**")
                    .permitAll()
                    // Ảnh sản phẩm công khai
                    .requestMatchers(HttpMethod.GET, "/uploads/**")
                    .permitAll()
                    // Xác thực công khai & cá nhân
                    .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/auth/me")
                    .authenticated()
                    .requestMatchers(HttpMethod.POST, "/api/auth/logout")
                    .authenticated()
                    // Danh mục & sản phẩm công khai cho khách chưa đăng nhập
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/category/active",
                        "/api/brand/all",
                        "/api/product/active",
                        "/api/product/active/discount",
                        "/api/product/active/category/*",
                        "/api/product/active/bestseller",
                        "/api/product/slug/*",
                        "/api/vouchers/available")
                    .permitAll()
                    // Kiểm tra mã giảm giá tại checkout: chỉ CUSTOMER
                    .requestMatchers(HttpMethod.POST, "/api/vouchers/validate")
                    .hasRole(customer)
                    // Quản trị mã giảm giá: chỉ ADMIN
                    .requestMatchers("/api/admin/vouchers", "/api/admin/vouchers/**")
                    .hasRole(admin)
                    // Thông tin cá nhân và đổi mật khẩu của chính tài khoản đăng nhập (cả 4 vai
                    // trò)
                    .requestMatchers(HttpMethod.GET, "/api/user/me")
                    .authenticated()
                    .requestMatchers(HttpMethod.PUT, "/api/user/me")
                    .authenticated()
                    .requestMatchers(HttpMethod.PATCH, "/api/user/me/password")
                    .authenticated()
                    // Quản trị tài khoản: chỉ ADMIN
                    .requestMatchers("/api/user/**")
                    .hasRole(admin)
                    // Danh mục: nhân viên/admin xem; chỉ ADMIN thay đổi
                    .requestMatchers(
                        HttpMethod.GET, "/api/category", "/api/category/all", "/api/category/*")
                    .hasAnyRole(admin, sales, warehouse)
                    .requestMatchers(HttpMethod.POST, "/api/category")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.PUT, "/api/category/*")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.PATCH, "/api/category/status/*")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.DELETE, "/api/category/*")
                    .hasRole(admin)
                    // Thương hiệu: nhân viên/admin xem; chỉ ADMIN thay đổi
                    .requestMatchers(HttpMethod.GET, "/api/brand", "/api/brand/*")
                    .hasAnyRole(admin, sales, warehouse)
                    .requestMatchers(HttpMethod.POST, "/api/brand")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.PUT, "/api/brand/*")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.DELETE, "/api/brand/*")
                    .hasRole(admin)
                    // Sản phẩm: bestseller quản trị chỉ ADMIN; xem danh sách/chi tiết cho
                    // ADMIN/SALES/WAREHOUSE
                    .requestMatchers(HttpMethod.GET, "/api/product/bestseller")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.GET, "/api/product", "/api/product/*")
                    .hasAnyRole(admin, sales, warehouse)
                    // Cập nhật tồn kho riêng: ADMIN & WAREHOUSE_STAFF
                    .requestMatchers(HttpMethod.PATCH, "/api/product/stock/*")
                    .hasAnyRole(admin, warehouse)
                    // Thêm/sửa/ẩn/xóa sản phẩm & ảnh: chỉ ADMIN
                    .requestMatchers(HttpMethod.POST, "/api/product")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.PUT, "/api/product/image", "/api/product/*")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.PATCH, "/api/product/status/*")
                    .hasRole(admin)
                    .requestMatchers(HttpMethod.DELETE, "/api/product/image/*", "/api/product/*")
                    .hasRole(admin)
                    // Sổ địa chỉ cá nhân: chỉ CUSTOMER (kiểm tra chủ sở hữu trong
                    // service/controller)
                    .requestMatchers(
                        HttpMethod.GET, "/api/address/me", "/api/address/*", "/api/address/*/*")
                    .hasRole(customer)
                    .requestMatchers(HttpMethod.POST, "/api/address")
                    .hasRole(customer)
                    .requestMatchers(HttpMethod.PUT, "/api/address/*")
                    .hasRole(customer)
                    .requestMatchers(HttpMethod.DELETE, "/api/address/*")
                    .hasRole(customer)
                    // Giỏ hàng cá nhân: chỉ CUSTOMER (kiểm tra chủ sở hữu trong service/controller)
                    .requestMatchers(HttpMethod.GET, "/api/cart/me", "/api/cart/*")
                    .hasRole(customer)
                    .requestMatchers(HttpMethod.POST, "/api/cart")
                    .hasRole(customer)
                    .requestMatchers(HttpMethod.PUT, "/api/cart/item/*")
                    .hasRole(customer)
                    .requestMatchers(HttpMethod.DELETE, "/api/cart/item/*")
                    .hasRole(customer)
                    // Thống kê doanh thu: chỉ ADMIN
                    .requestMatchers(HttpMethod.GET, "/api/order/statistics")
                    .hasRole(admin)
                    // Đơn hàng của khách hàng: chỉ CUSTOMER (kiểm tra chủ sở hữu)
                    .requestMatchers(HttpMethod.POST, "/api/order/me", "/api/order/user/*")
                    .hasRole(customer)
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/order/me",
                        "/api/order/me/*",
                        "/api/order/user/*",
                        "/api/order/user/*/*")
                    .hasRole(customer)
                    .requestMatchers(HttpMethod.PATCH, "/api/order/me/*/cancel")
                    .hasRole(customer)
                    // Quản trị đơn hàng: ADMIN & SALES_STAFF; xem chi tiết đơn theo ID kiểm tra
                    // owner cho CUSTOMER
                    .requestMatchers(HttpMethod.GET, "/api/order")
                    .hasAnyRole(admin, sales)
                    .requestMatchers(HttpMethod.GET, "/api/order/*")
                    .hasAnyRole(admin, sales, customer)
                    .requestMatchers(HttpMethod.PUT, "/api/order/*")
                    .hasAnyRole(admin, sales)
                    // Giao dịch thanh toán & MoMo
                    .requestMatchers(HttpMethod.GET, "/api/payment")
                    .hasAnyRole(admin, sales)
                    .requestMatchers(HttpMethod.POST, "/api/payment/momo/qr/*")
                    .hasRole(customer)
                    // Redirect trình duyệt & IPN server-to-server từ MoMo (IPN xác minh chữ ký
                    // HMAC-SHA256)
                    .requestMatchers(HttpMethod.GET, "/api/payment/momo/redirect")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/payment/momo/ipn")
                    .permitAll()
                    // Mặc định từ chối mọi endpoint chưa khai báo
                    .anyRequest()
                    .denyAll())
        .addFilterBefore(
            new JwtAuthenticationFilter(jwtUtils, userRepository),
            UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    Set<String> allowedOrigins = new LinkedHashSet<>();
    String rawOrigins =
        (corsAllowedOrigins != null && !corsAllowedOrigins.isBlank())
            ? corsAllowedOrigins + "," + frontendUrl
            : frontendUrl;
    Arrays.stream(rawOrigins.split(","))
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .forEach(allowedOrigins::add);
    config.setAllowedOrigins(List.copyOf(allowedOrigins));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(
        List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
    config.setAllowCredentials(false);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", config);
    source.registerCorsConfiguration("/uploads/**", config);
    return source;
  }
}
