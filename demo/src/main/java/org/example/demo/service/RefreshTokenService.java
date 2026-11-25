package org.example.demo.service;

import lombok.extern.slf4j.Slf4j;
import org.example.demo.dto.RefreshToken;
import org.example.demo.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

// 리프레시 토큰: 발급 · 회전 · 재사용 감지 · 폐기
@Slf4j
@Service
public class RefreshTokenService {

    public record Rotated(Long userId, String newToken) {
    }

    public static class InvalidRefreshTokenException extends RuntimeException {
        public InvalidRefreshTokenException(String message) {
            super(message);
        }
    }

    private final RefreshTokenRepository tokens;
    private final long ttlDays;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository tokens, @Value("${jwt.refresh-ttl-days}") long ttlDays) {
        this.tokens = tokens;
        this.ttlDays = ttlDays;
    }

    public long getTtlDays() {
        return ttlDays;
    }

    // 의미 없는 난수 32바이트. 원문은 쿠키로만 나가고 DB에는 해시만 남는다
    @Transactional
    public String issue(Long userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new RefreshToken(hash(raw), userId, Instant.now().plus(ttlDays, ChronoUnit.DAYS)));
        return raw;
    }

    // 갱신할 때마다 새 토큰으로 바꾼다(회전). 이미 쓴 토큰이 다시 오면 탈취로 보고 전부 끊는다
    // noRollbackFor: 예외를 던져도 "전부 끊기"는 DB에 반영돼야 한다
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Rotated rotate(String raw) {
        RefreshToken token = tokens.findByTokenHash(hash(raw))
                .orElseThrow(() -> new InvalidRefreshTokenException("모르는 리프레시 토큰"));

        if (token.isRevoked()) {
            int count = tokens.revokeAllByUserId(token.getUserId());
            log.warn("[AUTH] 재사용된 리프레시 토큰 감지 → userId={} 토큰 {}개 폐기", token.getUserId(), count);
            throw new InvalidRefreshTokenException("재사용된 리프레시 토큰 — 모든 기기 로그아웃");
        }
        if (token.isExpired()) {
            throw new InvalidRefreshTokenException("만료된 리프레시 토큰");
        }

        token.revoke();
        return new Rotated(token.getUserId(), issue(token.getUserId()));
    }

    // 로그아웃: 이 토큰만 끊는다
    @Transactional
    public void revoke(String raw) {
        tokens.findByTokenHash(hash(raw)).ifPresent(RefreshToken::revoke);
    }

    // 회원 삭제 등: 그 사용자의 토큰을 모두 끊는다
    @Transactional
    public void revokeAll(Long userId) {
        tokens.revokeAllByUserId(userId);
    }

    // 매일 새벽 4시: 만료된 토큰 삭제 (폐기된 토큰은 재사용 감지를 위해 만료 전까지 남겨 둔다)
    @Scheduled(cron = "0 0 4 * * *")
    @Transactional
    public void deleteExpired() {
        int count = tokens.deleteExpired(Instant.now());
        if (count > 0) {
            log.info("[AUTH] 만료된 리프레시 토큰 {}개 삭제", count);
        }
    }

    private static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
