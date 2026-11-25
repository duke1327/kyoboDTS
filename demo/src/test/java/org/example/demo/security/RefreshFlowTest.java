package org.example.demo.security;

import jakarta.servlet.http.Cookie;
import org.example.demo.dto.User;
import org.example.demo.repository.UserRepository;
import org.example.demo.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 프런트가 기대하는 갱신 흐름: 갱신 → 회전 → 재사용 감지 → 로그아웃
// @Transactional: 테스트가 끝나면 롤백되어 DB에 남지 않는다
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RefreshFlowTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    RefreshTokenService refreshTokens;

    @Autowired
    UserRepository users;

    private User someUser() {
        return users.save(new User("갱신테스트", "refresh-flow-test@example.com"));
    }

    private String newCookie(MvcResult result) {
        Cookie cookie = result.getResponse().getCookie(RefreshCookie.NAME);
        assertThat(cookie).isNotNull();
        return cookie.getValue();
    }

    @Test
    void 갱신하면_액세스토큰과_새_리프레시쿠키를_준다_그리고_그_토큰으로_API_호출() throws Exception {
        String first = refreshTokens.issue(someUser().getId());

        MvcResult result = mvc.perform(post("/api/auth/refresh").cookie(new Cookie(RefreshCookie.NAME, first)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String second = newCookie(result);
        assertThat(second).isNotEqualTo(first); // 회전

        String accessToken = com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("refresh-flow-test@example.com"));
    }

    @Test
    void 이미_쓴_리프레시토큰이_다시_오면_모든_토큰을_끊는다() throws Exception {
        String stolen = refreshTokens.issue(someUser().getId());

        MvcResult result = mvc.perform(post("/api/auth/refresh").cookie(new Cookie(RefreshCookie.NAME, stolen)))
                .andExpect(status().isOk()).andReturn();
        String current = newCookie(result);

        // 옛 토큰 재사용 → 401
        mvc.perform(post("/api/auth/refresh").cookie(new Cookie(RefreshCookie.NAME, stolen)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("재사용된 리프레시 토큰 — 모든 기기 로그아웃"));

        // 정상 사용자의 최신 토큰도 끊겼다
        mvc.perform(post("/api/auth/refresh").cookie(new Cookie(RefreshCookie.NAME, current)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 로그아웃하면_그_리프레시토큰으로_갱신할_수_없다() throws Exception {
        String token = refreshTokens.issue(someUser().getId());

        mvc.perform(post("/api/auth/logout").cookie(new Cookie(RefreshCookie.NAME, token)))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/refresh").cookie(new Cookie(RefreshCookie.NAME, token)))
                .andExpect(status().isUnauthorized());
    }
}
