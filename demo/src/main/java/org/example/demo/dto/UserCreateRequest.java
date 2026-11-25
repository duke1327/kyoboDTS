package org.example.demo.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// 화면의 사용자 등록 요청. 약관 동의(agreed)는 여기서만 검증하고 DB에는 저장하지 않는다
public record UserCreateRequest(
        @NotBlank(message = "이름은 필수입니다.")
        String name,

        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        String email,

        @NotNull(message = "약관 동의 여부는 필수입니다.")
        @AssertTrue(message = "이용 약관에 동의하세요")
        Boolean agreed
) {
}
