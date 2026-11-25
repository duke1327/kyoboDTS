package org.example.demo.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.example.demo.dto.User;
import org.example.demo.repository.UserRepository;
import org.example.demo.security.RefreshCookie;
import org.example.demo.service.AccessTokenService;
import org.example.demo.service.RefreshTokenService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// 구글 로그인 이후의 토큰 처리
// 로그인 자체는 /oauth2/authorization/google 이 하고, 성공하면 리프레시 쿠키가 심긴다 (5단계)
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AccessTokenService accessTokens;
    private final RefreshTokenService refreshTokens;
    private final UserRepository userRepository;

    @Operation(summary = "토큰 갱신", description = "리프레시 쿠키로 새 액세스 토큰을 받는다. 리프레시 토큰도 새것으로 바뀐다(회전)")
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refresh(
            @CookieValue(name = RefreshCookie.NAME, required = false) String refresh) {
        if (refresh == null || refresh.isBlank()) {
            return ResponseEntity.status(401).body(Map.of("error", "리프레시 토큰이 없습니다"));
        }
        try {
            RefreshTokenService.Rotated rotated = refreshTokens.rotate(refresh);
            User user = userRepository.findById(rotated.userId())
                    .orElseThrow(() -> new RefreshTokenService.InvalidRefreshTokenException("존재하지 않는 회원"));
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE,
                            RefreshCookie.of(rotated.newToken(), refreshTokens.getTtlDays()).toString())
                    .body(Map.of(
                            "accessToken", accessTokens.issue(user),
                            "expiresIn", accessTokens.getTtlSeconds()));
        } catch (RefreshTokenService.InvalidRefreshTokenException e) {
            return ResponseEntity.status(401)
                    .header(HttpHeaders.SET_COOKIE, RefreshCookie.expired().toString())
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "로그아웃", description = "서버의 리프레시 토큰을 폐기하고 쿠키를 지운다")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookie.NAME, required = false) String refresh) {
        if (refresh != null && !refresh.isBlank()) {
            refreshTokens.revoke(refresh);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, RefreshCookie.expired().toString())
                .build();
    }
}
