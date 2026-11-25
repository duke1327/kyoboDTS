package org.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserDto {
    private Long id;

    @NotBlank
    private String name;

    @NotBlank
    @Email
    private String email;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotBlank
    @Size(min = 4, message = "비밀번호는 4자 이상이어야합니다.")
    private String password;

    @NotNull
    @AssertTrue(message = "이용 약관에 동의하세요")
    private Boolean agreed;

    public UserDto(String name, String email) {
        this.name = name;
        this.email = email;
    }
}
