package org.example.demo.repository;

import org.example.demo.dto.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // 재사용 감지 시: 그 사용자의 살아 있는 토큰을 모두 끊는다 (모든 기기 로그아웃)
    @Modifying(flushAutomatically = true, clearAutomatically = true) // 벌크 쿼리 후 메모리의 낡은 엔티티를 비운다
    @Query("update RefreshToken t set t.revoked = true where t.userId = :userId and t.revoked = false")
    int revokeAllByUserId(@Param("userId") Long userId);

    // 정리 작업: 만료된 토큰 삭제
    @Modifying(flushAutomatically = true, clearAutomatically = true) // 벌크 쿼리 후 메모리의 낡은 엔티티를 비운다
    @Query("delete from RefreshToken t where t.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
