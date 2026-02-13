package com.github.wooyong.aidigest.auth;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthUserResponse(
        @Schema(description = "사용자 식별자", example = "1")
        Long id,
        @Schema(description = "사용자 이메일", example = "user@example.com")
        String email
) {
}
