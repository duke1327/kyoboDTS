package org.example.demo.security;

import org.example.demo.dto.User;
import org.example.demo.service.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 서버 전체를 띄워 보안 규칙을 확인한다 (로컬 MySQL 필요, 조회만 한다)
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    AccessTokenService accessTokens;

    @Test
    void 토큰_없이_회원목록은_401_JSON() throws Exception {
        mvc.perform(get("/user/list"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("인증이 필요합니다"));
    }

    @Test
    void 우리가_발급한_토큰이면_회원목록_200() throws Exception {
        User user = new User("테스트", "test@example.com");
        user.setId(999L);
        mvc.perform(get("/user/list").header("Authorization", "Bearer " + accessTokens.issue(user)))
                .andExpect(status().isOk());
    }

    @Test
    void 위조_토큰은_401() throws Exception {
        mvc.perform(get("/user/list").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 내정보는_토큰의_회원정보를_돌려준다() throws Exception {
        User user = new User("테스트", "test@example.com");
        user.setId(999L);
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + accessTokens.issue(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(999))
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    void 쿠키_없이_갱신하면_401_CSRF에_막히지_않는다() throws Exception {
        mvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("리프레시 토큰이 없습니다"));
    }

    @Test
    void 모르는_리프레시_토큰은_401_쿠키삭제() throws Exception {
        mvc.perform(post("/api/auth/refresh").cookie(new jakarta.servlet.http.Cookie(RefreshCookie.NAME, "nope")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void 구글_로그인_시작은_구글로_리다이렉트() throws Exception {
        mvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith("https://accounts.google.com/")))
                // MockMvc 는 포트 없이 요청한다. 실제 서버에서는 http://localhost:8080/login/oauth2/code/google
                .andExpect(header().string("Location", containsString("redirect_uri=http://localhost/login/oauth2/code/google")));
    }

    @Test
    void 프런트_preflight_는_쿠키_허용() throws Exception {
        mvc.perform(options("/user/list")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void 다른_출처_preflight_는_거부() throws Exception {
        mvc.perform(options("/user/list")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void 스웨거는_로그인_없이_열린다() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }
}
