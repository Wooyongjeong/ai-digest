package com.github.wooyong.aidigest.newsletter;

import com.github.wooyong.aidigest.config.NewsletterProperties;
import java.time.LocalDate;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class DummyNewsletterClient {

    private final RestClient.Builder restClientBuilder;
    private final NewsletterProperties newsletterProperties;

    /**
     * 외부 Dummy API를 호출해 심볼/날짜 기준 뉴스레터 콘텐츠를 생성한다.
     */
    public DummyNewsletterResponse generate(String stockSymbol, LocalDate targetDate) {
        RestClient restClient = restClientBuilder.baseUrl(newsletterProperties.dummyApiBaseUrl()).build();
        return restClient.post()
                .uri("/api/v1/newsletters/generate")
                .body(Map.of("stockSymbol", stockSymbol, "targetDate", targetDate.toString()))
                .retrieve()
                .body(DummyNewsletterResponse.class);
    }
}
