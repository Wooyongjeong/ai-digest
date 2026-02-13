package com.github.wooyong.aidigest.newsletter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record GeneratedNewsletterEvent(
        UUID eventId,
        OffsetDateTime occurredAt,
        String stockSymbol,
        LocalDate targetDate,
        String subject,
        String content
) {
}
