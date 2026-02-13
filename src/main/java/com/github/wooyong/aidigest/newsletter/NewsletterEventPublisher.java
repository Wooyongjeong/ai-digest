package com.github.wooyong.aidigest.newsletter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wooyong.aidigest.config.NewsletterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NewsletterEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final NewsletterProperties newsletterProperties;
    private final ObjectMapper objectMapper;

    /**
     * 뉴스레터 생성 요청 이벤트를 Kafka로 발행한다.
     */
    public void publishGenerateRequest(GenerateNewsletterRequestEvent event) {
        kafkaTemplate.send(newsletterProperties.generateTopic(), event.stockSymbol(), toJson(event));
    }

    /**
     * 뉴스레터 생성 완료 이벤트를 Kafka로 발행한다.
     */
    public void publishGenerated(GeneratedNewsletterEvent event) {
        kafkaTemplate.send(newsletterProperties.generatedTopic(), event.stockSymbol(), toJson(event));
    }

    private String toJson(Object event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize event", e);
        }
    }
}
