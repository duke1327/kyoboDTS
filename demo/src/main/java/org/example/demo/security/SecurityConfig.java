package org.example.demo.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class SecurityConfig {

    // ① API 체인: 액세스 토큰(Authorization: Bearer ...)으로만 인증. 세션을 만들지 않는다
    @Bean
    @Order(1)
    public SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/api/**", "/user/**")
                .cors(Customizer.withDefaults())
                // CSRF 끔: 액세스 토큰은 헤더로 보내므로 다른 사이트가 대신 보낼 수 없다.
                // 리프레시 쿠키는 SameSite=Strict + Path=/api/auth 로 교차 사이트 요청에 실리지 않는다(완화)
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()   // 갱신·로그아웃 (쿠키로 확인)
                        .anyRequest().authenticated())                 // /user/**, /api/me 등
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesConverter()))
                        .authenticationEntryPoint((req, res, e) -> writeJson(res, 401, "인증이 필요합니다"))
                        .accessDeniedHandler((req, res, e) -> writeJson(res, 403, "권한이 없습니다")))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) -> writeJson(res, 401, "인증이 필요합니다"))
                        .accessDeniedHandler((req, res, e) -> writeJson(res, 403, "권한이 없습니다")));
        return http.build();
    }

    // ② 나머지 주소: 구글 로그인 과정. 구글을 다녀오는 동안만 세션을 쓰고, 성공하면 버린다
    @Bean
    @Order(2)
    public SecurityFilterChain oauthChain(HttpSecurity http,
                                          GoogleLoginSuccessHandler successHandler,
                                          GoogleLoginFailureHandler failureHandler) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(oauth -> oauth
                        .successHandler(successHandler)
                        .failureHandler(failureHandler));
        return http.build();
    }

    // 토큰의 roles 클레임 ["USER"] → 권한 ROLE_USER
    private JwtAuthenticationConverter rolesConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    // React 개발 서버만 쿠키·Authorization 헤더를 실어 호출할 수 있다
    // (컨트롤러의 @CrossOrigin 대신 여기 한 곳에서 관리. 시큐리티 필터보다 먼저 preflight 를 처리한다)
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.frontend-url}") String frontendUrl) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(frontendUrl));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(true); // 리프레시 쿠키를 주고받으려면 필요
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private static void writeJson(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
