package com.github.wooyong.aidigest.newsletter;

import com.github.wooyong.aidigest.subscription.SubscriptionRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsletterDispatchService {

    private final SubscriptionRepository subscriptionRepository;
    private final NewsletterEventPublisher newsletterEventPublisher;

    /**
     * 대상 날짜와 구독 심볼 목록을 기준으로 생성 요청 이벤트를 발행한다.
     *
     * @return 발행한 심볼 개수
     */
    @Transactional(readOnly = true)
    public int publishGenerateRequests(LocalDate targetDate) {
        var symbols = subscriptionRepository.findDistinctSubscribedSymbols();
        for (String symbol : symbols) {
            GenerateNewsletterRequestEvent event = new GenerateNewsletterRequestEvent(
                    UUID.randomUUID(),
                    OffsetDateTime.now(),
                    symbol,
                    targetDate
            );
            newsletterEventPublisher.publishGenerateRequest(event);
            log.info("Published generate request: symbol={}, targetDate={}", symbol, targetDate);
        }
        return symbols.size();
    }
}
