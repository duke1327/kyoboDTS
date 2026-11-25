package org.example.demo.repository;

import org.example.demo.dto.AuthProvider;
import org.example.demo.dto.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // 구글 로그인: 구글 고유번호(sub)로 기존 회원 찾기
    Optional<User> findByProviderAndProviderId(AuthProvider provider, String providerId);

    // 구글 로그인: 같은 이메일의 기존 회원 찾기 (email_verified 일 때만 연결)
    Optional<User> findByEmail(String email);
}
