package org.example.demo.service;

import org.example.demo.dto.User;
import org.example.demo.security.JwtConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// DB·스프링 없이 액세스 토큰 발급 → 검증이 맞물리는지 확인한다
class AccessTokenServiceTest {

    private static final String SECRET = "test-secret-key-0123456789-abcdefghijklmnop";

    @Test
    void 발급한_토큰을_같은_키로_검증하면_회원정보가_나온다() {
        JwtConfig config = new JwtConfig(SECRET);
        AccessTokenService service = new AccessTokenService(config.jwtEncoder(), 900);
        User user = new User("홍길동", "hong@example.com");
        user.setId(42L);

        Jwt jwt = config.jwtDecoder().decode(service.issue(user));

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("email")).isEqualTo("hong@example.com");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("USER");
    }

    @Test
    void 다른_키로_서명한_토큰은_거부된다() {
        AccessTokenService other = new AccessTokenService(
                new JwtConfig("another-secret-key-0123456789-abcdefghijk").jwtEncoder(), 900);
        User user = new User("홍길동", "hong@example.com");
        user.setId(1L);
        JwtDecoder decoder = new JwtConfig(SECRET).jwtDecoder();

        assertThatThrownBy(() -> decoder.decode(other.issue(user))).isInstanceOf(JwtException.class);
    }

    @Test
    void 짧은_비밀키는_시작부터_막는다() {
        assertThatThrownBy(() -> new JwtConfig("short")).isInstanceOf(IllegalStateException.class);
    }
}
