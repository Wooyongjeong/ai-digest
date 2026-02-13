package com.github.wooyong.aidigest.newsletter;

public record DummyNewsletterResponse(
        String stockSymbol,
        String targetDate,
        String subject,
        String content,
        String generatedAt
) {
}
