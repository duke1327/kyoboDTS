package org.example.demo.security;

import org.springframework.http.ResponseCookie;

import java.time.Duration;

// 리프레시 토큰을 담는 쿠키 모양
public final class RefreshCookie {

    public static final String NAME = "refresh_token";
    private static final String PATH = "/api/auth"; // 갱신/로그아웃 주소에만 실린다

    private RefreshCookie() {
    }

    public static ResponseCookie of(String token, long ttlDays) {
        return ResponseCookie.from(NAME, token)
                .httpOnly(true)      // 자바스크립트(document.cookie)로 읽을 수 없다
                .secure(false)       // 로컬은 http. 운영(https)에서는 true
                .sameSite("Strict")  // 다른 사이트에서 시작한 요청에는 실리지 않는다 (localhost:5173 → 8080 은 같은 사이트)
                .path(PATH)
                .maxAge(Duration.ofDays(ttlDays))
                .build();
    }

    // 로그아웃·갱신 실패 시 브라우저의 쿠키를 지운다
    public static ResponseCookie expired() {
        return ResponseCookie.from(NAME, "")
                .httpOnly(true)
                .secure(false)
                .sameSite("Strict")
                .path(PATH)
                .maxAge(0)
                .build();
    }
}
