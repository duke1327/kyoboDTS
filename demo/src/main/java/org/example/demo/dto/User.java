package org.example.demo.dto;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// DB 테이블 모양만 정의한다. 입력 검증은 UserCreateRequest / UserUpdateRequest 에서 한다
// (엔티티에 검증을 두면 구글 가입처럼 agreed 없이 저장할 때 ConstraintViolationException 이 난다)
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"provider", "provider_id"}))
@Getter
@Setter
@NoArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AuthProvider provider;

    // 구글의 사용자 고유번호(sub). LOCAL 회원이면 null
    @Column(name = "provider_id")
    private String providerId;

    @Column(length = 20)
    private String role = "USER";

    // 화면 등록 폼으로 가입
    public User(String name, String email) {
        this.name = name;
        this.email = email;
        this.provider = AuthProvider.LOCAL;
    }

    // 구글 로그인으로 가입
    public static User ofGoogle(String name, String email, String sub) {
        User user = new User(name, email);
        user.provider = AuthProvider.GOOGLE;
        user.providerId = sub;
        return user;
    }
}
