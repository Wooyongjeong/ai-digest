package com.github.wooyong.aidigest.subscription;

import io.swagger.v3.oas.annotations.media.Schema;

public record SubscriptionItemResponse(
        @Schema(description = "주식 심볼", example = "AAPL")
        String symbol,
        @Schema(description = "종목명", example = "Apple Inc.")
        String name,
        @Schema(description = "거래소", example = "NASDAQ")
        String market
) {
}
