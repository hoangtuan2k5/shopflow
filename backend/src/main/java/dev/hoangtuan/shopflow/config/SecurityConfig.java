package dev.hoangtuan.shopflow.config;

import dev.hoangtuan.shopflow.model.access.Role;
import dev.hoangtuan.shopflow.repository.jdbc.AccountRepository;
import dev.hoangtuan.shopflow.security.AccountSessionValidationFilter;
import dev.hoangtuan.shopflow.security.AccountUserDetailsService;
import dev.hoangtuan.shopflow.security.AuthRequestFilter;
import java.time.Clock;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  private static final String WAREHOUSE = Role.WAREHOUSE.name();
  private static final String SHOP_OWNER = Role.SHOP_OWNER.name();

  @Bean
  Clock authClock() {
    return Clock.systemUTC();
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  SecurityContextRepository securityContextRepository() {
    return new HttpSessionSecurityContextRepository();
  }

  @Bean
  AuthenticationManager authenticationManager(
      AccountUserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
    DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
    provider.setPasswordEncoder(passwordEncoder);
    return new ProviderManager(provider);
  }

  /**
   * Ma trận quyền đầy đủ nằm trong {@code docs/api-authorization-spec.md}. Quy tắc ở đây đóng mặc
   * định: {@code anyRequest().authenticated()} là lưới cuối, nên một endpoint mới quên khai báo sẽ
   * bị chặn chứ không lọt.
   *
   * <p>Riêng {@code PATCH /returns/{id}} chỉ chặn được ở mức vai trò tại đây; việc kho không được
   * duyệt hay từ chối đổi trả phụ thuộc vào nội dung request nên nằm trong {@link
   * dev.hoangtuan.shopflow.controller.ReturnController}.
   */
  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      SecurityContextRepository securityContextRepository,
      AccountRepository accountRepository,
      GoogleOAuthConfig google,
      ClientRegistrationRepository clients,
      @Value("${shopflow.auth.allowed-origins}") Set<String> allowedOrigins)
      throws Exception {
    google.configure(http, clients);
    return http.addFilterAfter(
            new AccountSessionValidationFilter(accountRepository),
            SecurityContextHolderFilter.class)
        .addFilterBefore(new AuthRequestFilter(allowedOrigins), CsrfFilter.class)
        .authorizeHttpRequests(
            requests ->
                requests
                    .requestMatchers(HttpMethod.GET, "/products", "/products/*")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/products/*/image")
                    .hasRole(SHOP_OWNER)
                    .requestMatchers(HttpMethod.POST, "/chat/messages")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/orders")
                    .authenticated()
                    .requestMatchers(HttpMethod.POST, "/orders/*/payments")
                    .authenticated()
                    .requestMatchers(
                        "/auth/login",
                        "/auth/logout",
                        "/auth/session",
                        "/auth/registrations",
                        "/auth/registrations/verify",
                        "/auth/otp/resend",
                        "/auth/password/forgot",
                        "/auth/password/reset",
                        "/auth/google/link",
                        "/oauth2/authorization/google",
                        "/login/oauth2/code/google")
                    .permitAll()
                    .requestMatchers("/actuator/health", "/actuator/health/*")
                    .permitAll()
                    // Ở staging springdoc bị tắt bằng property, xem application-staging.yml.
                    .requestMatchers(
                        "/v3/api-docs", "/v3/api-docs/*", "/swagger-ui.html", "/swagger-ui/*")
                    .permitAll()
                    .requestMatchers("/catalog-index", "/catalog-index/**")
                    .hasRole(SHOP_OWNER)
                    .requestMatchers("/chat-history", "/chat-history/**")
                    .hasRole(SHOP_OWNER)
                    .requestMatchers("/dashboard", "/dashboard/**")
                    .hasRole(SHOP_OWNER)
                    .requestMatchers(HttpMethod.GET, "/returns/orders")
                    .hasRole(SHOP_OWNER)
                    .requestMatchers(HttpMethod.POST, "/returns")
                    .hasRole(SHOP_OWNER)
                    .requestMatchers("/inventory", "/inventory/*/**")
                    .hasAnyRole(WAREHOUSE, SHOP_OWNER)
                    .requestMatchers(HttpMethod.POST, "/receivings")
                    .hasAnyRole(WAREHOUSE, SHOP_OWNER)
                    .requestMatchers(HttpMethod.GET, "/deliveries")
                    .hasAnyRole(WAREHOUSE, SHOP_OWNER)
                    .requestMatchers(HttpMethod.PATCH, "/orders/*/delivery")
                    .hasAnyRole(WAREHOUSE, SHOP_OWNER)
                    .requestMatchers(HttpMethod.GET, "/returns")
                    .hasAnyRole(WAREHOUSE, SHOP_OWNER)
                    .requestMatchers(HttpMethod.PATCH, "/returns/*")
                    .hasAnyRole(WAREHOUSE, SHOP_OWNER)
                    .anyRequest()
                    .authenticated())
        .securityContext(context -> context.securityContextRepository(securityContextRepository))
        // Mặc định của Spring khi không khai báo cơ chế đăng nhập nào là trả 403 cho cả người
        // chưa đăng nhập. Contract phân biệt: chưa đăng nhập là 401, sai vai trò mới là 403.
        .exceptionHandling(
            handling ->
                handling
                    .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                    .accessDeniedHandler(
                        (request, response, denied) -> {
                          if (request
                              .getRequestURI()
                              .substring(request.getContextPath().length())
                              .startsWith("/auth/")) AuthRequestFilter.forbidden(response);
                          else response.sendError(403);
                        }))
        // spa() thay cho việc chỉ đặt CookieCsrfTokenRepository: nó kèm luôn
        // SpaCsrfTokenRequestHandler. Handler mặc định là XorCsrfTokenRequestAttributeHandler, đọc
        // header bằng Base64.getUrlDecoder() rồi XOR, trong khi cookie chứa token thô — axios gửi
        // lại đúng giá trị trong cookie nên không bao giờ khớp và mọi request ghi bị chặn.
        // Cookie đọc được bằng JavaScript là chủ ý: token này chống CSRF, không phải bí mật cần
        // giấu khỏi trang của mình.
        .csrf(
            csrf ->
                csrf.spa()
                    // Người gọi chưa có phiên thì chưa có gì để giả mạo.
                    .ignoringRequestMatchers(
                        PathPatternRequestMatcher.withDefaults()
                            .matcher(HttpMethod.POST, "/auth/login")))
        .httpBasic(basic -> basic.disable())
        .formLogin(form -> form.disable())
        .logout(logout -> logout.disable())
        .build();
  }
}
