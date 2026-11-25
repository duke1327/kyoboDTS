package org.example.demo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.demo.dto.AuthProvider;
import org.example.demo.dto.User;
import org.example.demo.dto.UserUpdateRequest;
import org.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;

    public List<User> getUserList() {
        return userRepository.findAll();
    }

    public void addUser(User user) {
        userRepository.save(user);
    }

    public User updateUser(Long id, UserUpdateRequest request) {
        User foundUser = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("[USER] 존재하지 않는 회원입니다. id={}", id);
                    return new RuntimeException("존재하지 않는 회원입니다.");
                });

        foundUser.setName(request.name());
        foundUser.setEmail(request.email());

        return userRepository.save(foundUser);
    }

    public void deleteUser(Long id) {
        User foundUser = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("[USER] 존재하지 않는 회원입니다. id={}", id);
                    return new RuntimeException("존재하지 않는 회원입니다.");
                });

        refreshTokenService.revokeAll(foundUser.getId()); // 삭제된 회원의 로그인 상태도 끊는다
        userRepository.delete(foundUser);
    }

    // 구글 로그인 → 우리 회원
    // 1) 구글 고유번호(sub)로 이미 연결된 회원이면 그대로
    // 2) 같은 이메일의 기존 회원이 있으면, 구글이 이메일 소유를 확인(email_verified)했을 때만 연결
    //    (확인 안 된 이메일로 연결하면 남의 계정을 가로챌 수 있다)
    // 3) 둘 다 아니면 새로 가입
    @Transactional
    public User findOrCreateGoogleUser(String sub, String email, boolean emailVerified, String name) {
        Optional<User> linked = userRepository.findByProviderAndProviderId(AuthProvider.GOOGLE, sub);
        if (linked.isPresent()) {
            return linked.get();
        }
        if (email == null || email.isBlank()) {
            throw new IllegalStateException("구글 계정에 이메일이 없습니다 (scope 에 email 이 있는지 확인)");
        }

        Optional<User> sameEmail = userRepository.findByEmail(email);
        if (sameEmail.isPresent()) {
            if (!emailVerified) {
                throw new IllegalStateException("확인되지 않은 이메일이라 기존 회원과 연결하지 않습니다: " + email);
            }
            User user = sameEmail.get();
            user.setProvider(AuthProvider.GOOGLE);
            user.setProviderId(sub);
            log.info("[USER] 기존 회원을 구글 계정과 연결: id={}", user.getId());
            return user; // @Transactional 이 끝나면 변경 내용이 저장된다
        }

        String displayName = (name == null || name.isBlank()) ? email.substring(0, email.indexOf('@')) : name;
        User created = userRepository.save(User.ofGoogle(displayName, email, sub));
        log.info("[USER] 구글 회원 가입: id={}", created.getId());
        return created;
    }
}
