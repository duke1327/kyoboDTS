package org.example.demo.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.example.demo.dto.User;
import org.example.demo.service.RefreshTokenService;
import org.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

// 구글 로그인이 끝나면: 우리 회원으로 연결(없으면 가입) → 리프레시 쿠키 발급 → 프런트로 돌려보낸다
@Slf4j
@Component
public class GoogleLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserService userService;
    private final RefreshTokenService refreshTokens;
    private final String frontendUrl;

    public GoogleLoginSuccessHandler(UserService userService, RefreshTokenService refreshTokens,
                                     @Value("${app.frontend-url}") String frontendUrl) {
        this.userService = userService;
        this.refreshTokens = refreshTokens;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        // scope 에 openid 가 있으므로 구글이 준 사용자 정보는 OidcUser 다
        OidcUser google = (OidcUser) authentication.getPrincipal();

        User user;
        try {
            user = userService.findOrCreateGoogleUser(
                    google.getSubject(),                         // 구글 고유번호(sub). 이메일이 바뀌어도 그대로다
                    google.getEmail(),
                    Boolean.TRUE.equals(google.getEmailVerified()),
                    google.getFullName());
        } catch (IllegalStateException e) {
            log.warn("[AUTH] 구글 로그인 연결 실패: {}", e.getMessage());
            finish(request);
            response.sendRedirect(frontendUrl + "/login?error=link_failed");
            return;
        }

        finish(request);
        // 토큰을 주소에 붙이지 않는다(브라우저 기록·로그에 남는다). 리프레시 쿠키만 심고,
        // 프런트가 ?social=ok 를 보면 /api/auth/refresh 로 액세스 토큰을 받는다
        response.addHeader(HttpHeaders.SET_COOKIE,
                RefreshCookie.of(refreshTokens.issue(user.getId()), refreshTokens.getTtlDays()).toString());
        log.info("[AUTH] 구글 로그인 성공: userId={}", user.getId());
        response.sendRedirect(frontendUrl + "/?social=ok");
    }

    // 구글을 다녀오는 동안만 쓴 세션은 버린다. 이후는 토큰으로만
    private void finish(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
