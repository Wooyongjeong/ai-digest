package com.github.wooyong.aidigest.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @Schema(description = "사용자 이메일", example = "user@example.com")
        @Email @NotBlank String email,
        @Schema(description = "로그인 비밀번호(최소 8자)", example = "password1234")
        @NotBlank @Size(min = 8, max = 100) String password
) {
}
