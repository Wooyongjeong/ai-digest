package com.github.wooyong.aidigest.subscription;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.wooyong.aidigest.common.ApiException;
import com.github.wooyong.aidigest.stock.Stock;
import com.github.wooyong.aidigest.stock.StockRepository;
import com.github.wooyong.aidigest.user.UserAccount;
import com.github.wooyong.aidigest.user.UserAccountService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private StockRepository stockRepository;

    @Mock
    private UserAccountService userAccountService;

    @InjectMocks
    private SubscriptionService subscriptionService;

    private UserAccount user;

    @BeforeEach
    void setUp() {
        user = UserAccount.builder().email("user@example.com").passwordHash("x").build();
        ReflectionTestUtils.setField(user, "id", 1L);
    }

    @Test
    void listMySubscriptionsReturnsMappedDtos() {
        Stock stock = Stock.builder().symbol("AAPL").name("Apple").market("NASDAQ").build();
        Subscription subscription = Subscription.builder().user(user).stock(stock).build();

        when(userAccountService.getByEmail("user@example.com")).thenReturn(user);
        when(subscriptionRepository.findAllByUserIdWithStock(1L)).thenReturn(List.of(subscription));

        List<SubscriptionItemResponse> result = subscriptionService.listMySubscriptions("user@example.com");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().symbol()).isEqualTo("AAPL");
        assertThat(result.getFirst().name()).isEqualTo("Apple");
    }

    @Test
    void subscribeCreatesStockAndSubscriptionWhenNotExists() {
        SubscribeRequest request = new SubscribeRequest("aapl", "Apple Inc.", "nasdaq");
        Stock savedStock = Stock.builder().symbol("AAPL").name("Apple Inc.").market("NASDAQ").build();

        when(userAccountService.getByEmail("user@example.com")).thenReturn(user);
        when(stockRepository.findBySymbol("AAPL")).thenReturn(Optional.empty());
        when(stockRepository.save(any(Stock.class))).thenReturn(savedStock);
        when(subscriptionRepository.findByUserIdAndStockSymbol(1L, "AAPL")).thenReturn(Optional.empty());

        SubscriptionItemResponse result = subscriptionService.subscribe("user@example.com", request);

        assertThat(result.symbol()).isEqualTo("AAPL");
        verify(subscriptionRepository).save(any(Subscription.class));
    }

    @Test
    void subscribeThrowsWhenAlreadySubscribed() {
        SubscribeRequest request = new SubscribeRequest("AAPL", "Apple Inc.", "NASDAQ");
        Stock stock = Stock.builder().symbol("AAPL").name("Apple Inc.").market("NASDAQ").build();
        Subscription existing = Subscription.builder().user(user).stock(stock).build();

        when(userAccountService.getByEmail("user@example.com")).thenReturn(user);
        when(stockRepository.findBySymbol("AAPL")).thenReturn(Optional.of(stock));
        when(subscriptionRepository.findByUserIdAndStockSymbol(1L, "AAPL")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> subscriptionService.subscribe("user@example.com", request))
                .isInstanceOf(ApiException.class)
                .hasMessage("Already subscribed to AAPL");
    }

    @Test
    void unsubscribeDeletesSubscription() {
        Stock stock = Stock.builder().symbol("AAPL").name("Apple").market("NASDAQ").build();
        Subscription existing = Subscription.builder().user(user).stock(stock).build();

        when(userAccountService.getByEmail("user@example.com")).thenReturn(user);
        when(subscriptionRepository.findByUserIdAndStockSymbol(1L, "AAPL")).thenReturn(Optional.of(existing));

        subscriptionService.unsubscribe("user@example.com", "aapl");

        verify(subscriptionRepository).delete(existing);
    }

    @Test
    void unsubscribeThrowsWhenNotFound() {
        when(userAccountService.getByEmail("user@example.com")).thenReturn(user);
        when(subscriptionRepository.findByUserIdAndStockSymbol(1L, "AAPL")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subscriptionService.unsubscribe("user@example.com", "aapl"))
                .isInstanceOf(ApiException.class)
                .hasMessage("Subscription not found for symbol: AAPL");
    }
}
