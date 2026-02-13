package com.github.wooyong.aidigest.newsletter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.wooyong.aidigest.subscription.SubscriptionRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NewsletterDispatchServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private NewsletterEventPublisher newsletterEventPublisher;

    @InjectMocks
    private NewsletterDispatchService newsletterDispatchService;

    @Test
    void publishGenerateRequestsPublishesForAllSymbols() {
        when(subscriptionRepository.findDistinctSubscribedSymbols()).thenReturn(List.of("AAPL", "TSLA"));

        int count = newsletterDispatchService.publishGenerateRequests(LocalDate.parse("2026-02-13"));

        assertThat(count).isEqualTo(2);
        verify(newsletterEventPublisher, times(2)).publishGenerateRequest(any(GenerateNewsletterRequestEvent.class));
    }

    @Test
    void publishGenerateRequestsReturnsZeroWhenNoSubscriptions() {
        when(subscriptionRepository.findDistinctSubscribedSymbols()).thenReturn(List.of());

        int count = newsletterDispatchService.publishGenerateRequests(LocalDate.parse("2026-02-13"));

        assertThat(count).isZero();
        verify(newsletterEventPublisher, times(0)).publishGenerateRequest(any(GenerateNewsletterRequestEvent.class));
    }
}
