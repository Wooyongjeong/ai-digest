package com.github.wooyong.aidigest.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(description = "로그인 이메일", example = "user@example.com")
        @Email @NotBlank String email,
        @Schema(description = "로그인 비밀번호", example = "password1234")
        @NotBlank String password
) {
}
