package org.example.demo.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MeController {

    @Operation(summary = "내 정보", description = "액세스 토큰에 담긴 로그인 사용자 정보")
    @GetMapping("/api/me")
    public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
        return Map.of(
                "id", Long.valueOf(jwt.getSubject()),
                "name", jwt.getClaimAsString("name"),
                "email", jwt.getClaimAsString("email"),
                "roles", jwt.getClaimAsStringList("roles"));
    }
}
