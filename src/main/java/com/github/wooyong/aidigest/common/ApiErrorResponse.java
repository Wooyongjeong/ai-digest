package com.github.wooyong.aidigest.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

public record ApiErrorResponse(
        @Schema(description = "에러 발생 시각", example = "2026-02-13T17:20:00+09:00")
        OffsetDateTime timestamp,
        @Schema(description = "HTTP 상태 코드", example = "400")
        int status,
        @Schema(description = "HTTP 에러 이름", example = "Bad Request")
        String error,
        @Schema(description = "에러 메시지", example = "Email already exists")
        String message,
        @Schema(description = "요청 경로", example = "/api/v1/auth/signup")
        String path
) {
}
