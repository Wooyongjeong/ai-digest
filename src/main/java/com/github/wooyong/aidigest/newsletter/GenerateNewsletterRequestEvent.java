package com.github.wooyong.aidigest.newsletter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record GenerateNewsletterRequestEvent(
        UUID eventId,
        OffsetDateTime occurredAt,
        String stockSymbol,
        LocalDate targetDate
) {
}
