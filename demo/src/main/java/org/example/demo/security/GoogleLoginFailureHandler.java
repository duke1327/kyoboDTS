package org.example.demo.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

// 구글 로그인 실패(사용자가 취소, 설정 오류 등) → 프런트로 돌려보내 안내한다
@Slf4j
@Component
public class GoogleLoginFailureHandler implements AuthenticationFailureHandler {

    private final String frontendUrl;

    public GoogleLoginFailureHandler(@Value("${app.frontend-url}") String frontendUrl) {
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        // 예: access_denied(사용자가 취소), invalid_client(client-id/secret 오류), authorization_request_not_found
        String reason = exception instanceof OAuth2AuthenticationException oauth
                ? oauth.getError().getErrorCode()
                : "login_failed";
        log.warn("[AUTH] 구글 로그인 실패: {} ({})", reason, exception.getMessage());
        response.sendRedirect(frontendUrl + "/login?error=" + URLEncoder.encode(reason, StandardCharsets.UTF_8));
    }
}
