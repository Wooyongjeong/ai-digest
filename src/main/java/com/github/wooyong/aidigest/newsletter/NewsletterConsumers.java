package com.github.wooyong.aidigest.newsletter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wooyong.aidigest.mail.MailService;
import com.github.wooyong.aidigest.stock.Stock;
import com.github.wooyong.aidigest.stock.StockRepository;
import com.github.wooyong.aidigest.subscription.SubscriptionRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class NewsletterConsumers {

    private final ObjectMapper objectMapper;
    private final DummyNewsletterClient dummyNewsletterClient;
    private final NewsletterRepository newsletterRepository;
    private final StockRepository stockRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final NewsletterEventPublisher newsletterEventPublisher;
    private final MailService mailService;

    /**
     * 생성 요청 이벤트를 소비해 Dummy API로 뉴스레터를 만들고, 생성 완료 이벤트를 다시 발행한다.
     *
     * <p>동일 종목/일자 뉴스레터가 이미 존재하면 내용을 갱신하고 없으면 신규 생성한다.</p>
     */
    @KafkaListener(topics = "${app.newsletter.generate-topic}", groupId = "newsletter-generator")
    @Transactional
    public void consumeGenerateRequest(String payload) {
        GenerateNewsletterRequestEvent event = fromJson(payload, GenerateNewsletterRequestEvent.class);

        Stock stock = stockRepository.findBySymbol(event.stockSymbol())
                .orElseThrow(() -> new IllegalStateException("Unknown stock symbol: " + event.stockSymbol()));

        DummyNewsletterResponse generated = dummyNewsletterClient.generate(event.stockSymbol(), event.targetDate());
        String sourcePayload = toJson(generated);

        Newsletter newsletter = newsletterRepository.findByStockSymbolAndTargetDate(event.stockSymbol(), event.targetDate())
                .map(existing -> {
                    existing.replaceGenerated(generated.subject(), generated.content(), sourcePayload);
                    return existing;
                })
                .orElseGet(() -> Newsletter.builder()
                        .stock(stock)
                        .targetDate(event.targetDate())
                        .subject(generated.subject())
                        .content(generated.content())
                        .sourcePayload(sourcePayload)
                        .status(NewsletterStatus.GENERATED)
                        .build());

        newsletterRepository.save(newsletter);

        GeneratedNewsletterEvent generatedEvent = new GeneratedNewsletterEvent(
                UUID.randomUUID(),
                OffsetDateTime.now(),
                event.stockSymbol(),
                event.targetDate(),
                generated.subject(),
                generated.content()
        );
        newsletterEventPublisher.publishGenerated(generatedEvent);
        log.info("Generated newsletter for symbol={}, targetDate={}", event.stockSymbol(), event.targetDate());
    }

    /**
     * 생성 완료 이벤트를 소비해 해당 종목 구독자들에게 메일을 발송한다.
     *
     * <p>모든 메일 발송 성공 시 상태를 SENT로 전환하고, 예외 발생 시 FAILED로 마킹 후 예외를 재던진다.</p>
     */
    @KafkaListener(topics = "${app.newsletter.generated-topic}", groupId = "newsletter-mail-sender")
    @Transactional
    public void consumeGenerated(String payload) {
        GeneratedNewsletterEvent event = fromJson(payload, GeneratedNewsletterEvent.class);
        List<String> recipients = subscriptionRepository.findDistinctUserEmailsBySymbol(event.stockSymbol());

        Newsletter newsletter = newsletterRepository.findByStockSymbolAndTargetDate(event.stockSymbol(), event.targetDate())
                .orElseThrow(() -> new IllegalStateException("Newsletter not found for symbol/date"));

        try {
            for (String recipient : recipients) {
                mailService.sendHtml(recipient, event.subject(), event.content());
            }
            newsletter.markSent();
            log.info("Sent newsletter for symbol={}, recipients={}", event.stockSymbol(), recipients.size());
        } catch (RuntimeException ex) {
            newsletter.markFailed();
            log.error("Failed sending newsletter for symbol={}", event.stockSymbol(), ex);
            throw ex;
        }
    }

    private <T> T fromJson(String payload, Class<T> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to parse payload", e);
        }
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize payload", e);
        }
    }
}
