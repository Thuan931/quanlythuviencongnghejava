package com.example.quanlythuvien.config;

import com.example.quanlythuvien.repository.UserRepository;
import com.example.quanlythuvien.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserRepository userRepository;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return email -> userRepository.findByEmail(email == null ? "" : email.trim().toLowerCase())
                .map(user -> org.springframework.security.core.userdetails.User
                        .withUsername(user.getEmail())
                        .password(user.getMatKhau())
                        .roles(user.getVaiTro().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + email));
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler(UserService userService) {
        return (request, response, authentication) -> {
            userService.findByEmail(authentication.getName()).ifPresent(userService::markLogin);
            boolean staff = authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")
                            || authority.getAuthority().equals("ROLE_STAFF"));
            response.sendRedirect(staff ? "/admin" : "/");
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AuthenticationSuccessHandler successHandler) throws Exception {
        http.csrf(csrf -> csrf.ignoringRequestMatchers("/vnpay/ipn", "/ws/**"))
                .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/sach/**", "/the-loai/**", "/tim-kiem", "/gioi-thieu", "/lien-he",
                        "/chinh-sach", "/ebook", "/ebook/{id}", "/ebook/xem-thu/**", "/ebook/doc/*/trang/**",
                        "/dang-nhap", "/dang-ky", "/dang-ky/**", "/google/**",
                        "/vnpay/return", "/vnpay/ipn",
                        "/css/**", "/js/**", "/images/**", "/vendor/**", "/uploads/**", "/qr/**",
                        "/api/public/**", "/error", "/favicon.ico").permitAll()
                .requestMatchers("/admin/cau-hinh/**", "/admin/nguoi-dung/**").hasRole("ADMIN")
                .requestMatchers("/admin/**").hasAnyRole("ADMIN", "STAFF")
                .requestMatchers("/vi/**", "/gio-hang/**", "/thanh-toan/**", "/don-thue/**",
                        "/ebook/cua-toi/**", "/ebook/doc/**", "/ebook/mua/**", "/ebook/thanh-toan/**",
                        "/vnpay/**", "/thong-bao/**", "/tai-khoan/**", "/yeu-thich/**", "/danh-gia/**").authenticated()
                .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/dang-nhap")
                        .loginProcessingUrl("/dang-nhap")
                        .usernameParameter("email")
                        .passwordParameter("matKhau")
                        .successHandler(successHandler)
                        .failureUrl("/dang-nhap?error=true")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/dang-xuat")
                        .logoutSuccessUrl("/dang-nhap?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", "remember-me"))
                .exceptionHandling(handling -> handling.accessDeniedPage("/loi/403"));
        return http.build();
    }
}
