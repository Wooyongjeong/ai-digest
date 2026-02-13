package com.github.wooyong.aidigest.newsletter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wooyong.aidigest.mail.MailService;
import com.github.wooyong.aidigest.stock.Stock;
import com.github.wooyong.aidigest.stock.StockRepository;
import com.github.wooyong.aidigest.subscription.SubscriptionRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NewsletterConsumersTest {

    @Mock
    private DummyNewsletterClient dummyNewsletterClient;

    @Mock
    private NewsletterRepository newsletterRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private NewsletterEventPublisher newsletterEventPublisher;

    @Mock
    private MailService mailService;

    private ObjectMapper objectMapper;

    private NewsletterConsumers newsletterConsumers;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        newsletterConsumers = new NewsletterConsumers(
                objectMapper,
                dummyNewsletterClient,
                newsletterRepository,
                stockRepository,
                subscriptionRepository,
                newsletterEventPublisher,
                mailService
        );
    }

    @Test
    void consumeGenerateRequestCreatesNewsletterAndPublishesGeneratedEvent() throws Exception {
        GenerateNewsletterRequestEvent requestEvent = new GenerateNewsletterRequestEvent(
                UUID.randomUUID(),
                OffsetDateTime.now(),
                "AAPL",
                LocalDate.parse("2026-02-13")
        );
        String payload = objectMapper.writeValueAsString(requestEvent);

        Stock stock = Stock.builder().symbol("AAPL").name("Apple").market("NASDAQ").build();
        DummyNewsletterResponse generated = new DummyNewsletterResponse(
                "AAPL",
                "2026-02-13",
                "[AAPL] Morning Digest - 2026-02-13",
                "<html>content</html>",
                "2026-02-13T06:00:00+09:00"
        );

        when(stockRepository.findBySymbol("AAPL")).thenReturn(Optional.of(stock));
        when(dummyNewsletterClient.generate("AAPL", LocalDate.parse("2026-02-13"))).thenReturn(generated);
        when(newsletterRepository.findByStockSymbolAndTargetDate("AAPL", LocalDate.parse("2026-02-13")))
                .thenReturn(Optional.empty());

        newsletterConsumers.consumeGenerateRequest(payload);

        ArgumentCaptor<Newsletter> newsletterCaptor = ArgumentCaptor.forClass(Newsletter.class);
        verify(newsletterRepository).save(newsletterCaptor.capture());
        assertThat(newsletterCaptor.getValue().getStatus()).isEqualTo(NewsletterStatus.GENERATED);
        assertThat(newsletterCaptor.getValue().getSubject()).isEqualTo(generated.subject());

        verify(newsletterEventPublisher).publishGenerated(any(GeneratedNewsletterEvent.class));
    }

    @Test
    void consumeGeneratedSendsMailAndMarksSent() throws Exception {
        GeneratedNewsletterEvent event = new GeneratedNewsletterEvent(
                UUID.randomUUID(),
                OffsetDateTime.now(),
                "AAPL",
                LocalDate.parse("2026-02-13"),
                "subject",
                "<html>content</html>"
        );
        String payload = objectMapper.writeValueAsString(event);

        Stock stock = Stock.builder().symbol("AAPL").name("Apple").market("NASDAQ").build();
        Newsletter newsletter = Newsletter.builder()
                .stock(stock)
                .targetDate(LocalDate.parse("2026-02-13"))
                .subject("subject")
                .content("<html>content</html>")
                .status(NewsletterStatus.GENERATED)
                .build();

        when(subscriptionRepository.findDistinctUserEmailsBySymbol("AAPL"))
                .thenReturn(List.of("a@example.com", "b@example.com"));
        when(newsletterRepository.findByStockSymbolAndTargetDate("AAPL", LocalDate.parse("2026-02-13")))
                .thenReturn(Optional.of(newsletter));

        newsletterConsumers.consumeGenerated(payload);

        verify(mailService, times(2)).sendHtml(any(), any(), any());
        assertThat(newsletter.getStatus()).isEqualTo(NewsletterStatus.SENT);
    }

    @Test
    void consumeGeneratedMarksFailedWhenMailThrows() throws Exception {
        GeneratedNewsletterEvent event = new GeneratedNewsletterEvent(
                UUID.randomUUID(),
                OffsetDateTime.now(),
                "AAPL",
                LocalDate.parse("2026-02-13"),
                "subject",
                "<html>content</html>"
        );
        String payload = objectMapper.writeValueAsString(event);

        Stock stock = Stock.builder().symbol("AAPL").name("Apple").market("NASDAQ").build();
        Newsletter newsletter = Newsletter.builder()
                .stock(stock)
                .targetDate(LocalDate.parse("2026-02-13"))
                .subject("subject")
                .content("<html>content</html>")
                .status(NewsletterStatus.GENERATED)
                .build();

        when(subscriptionRepository.findDistinctUserEmailsBySymbol("AAPL")).thenReturn(List.of("a@example.com"));
        when(newsletterRepository.findByStockSymbolAndTargetDate("AAPL", LocalDate.parse("2026-02-13")))
                .thenReturn(Optional.of(newsletter));
        doThrow(new IllegalStateException("mail-fail"))
                .when(mailService)
                .sendHtml("a@example.com", "subject", "<html>content</html>");

        assertThatThrownBy(() -> newsletterConsumers.consumeGenerated(payload))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("mail-fail");

        assertThat(newsletter.getStatus()).isEqualTo(NewsletterStatus.FAILED);
    }
}
