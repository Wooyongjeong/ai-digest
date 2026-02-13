package com.github.wooyong.aidigest.subscription;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubscribeRequest(
        @Schema(description = "주식 심볼", example = "AAPL")
        @NotBlank @Size(max = 20) String symbol,
        @Schema(description = "종목명", example = "Apple Inc.")
        @NotBlank @Size(max = 255) String name,
        @Schema(description = "거래소", example = "NASDAQ")
        @NotBlank @Size(max = 50) String market
) {
}
