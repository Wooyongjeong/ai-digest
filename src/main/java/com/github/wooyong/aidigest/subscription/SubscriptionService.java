package com.github.wooyong.aidigest.subscription;

import com.github.wooyong.aidigest.common.ApiException;
import com.github.wooyong.aidigest.stock.Stock;
import com.github.wooyong.aidigest.stock.StockRepository;
import com.github.wooyong.aidigest.user.UserAccount;
import com.github.wooyong.aidigest.user.UserAccountService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final StockRepository stockRepository;
    private final UserAccountService userAccountService;

    /**
     * 현재 사용자의 구독 종목 목록을 조회한다.
     */
    @Transactional(readOnly = true)
    public List<SubscriptionItemResponse> listMySubscriptions(String email) {
        UserAccount user = userAccountService.getByEmail(email);
        return subscriptionRepository.findAllByUserIdWithStock(user.getId()).stream()
                .map(sub -> new SubscriptionItemResponse(
                        sub.getStock().getSymbol(),
                        sub.getStock().getName(),
                        sub.getStock().getMarket()))
                .toList();
    }

    /**
     * 종목 구독을 생성한다.
     *
     * <p>심볼/거래소는 대문자로 정규화한다.
     * 종목이 미등록 상태면 생성하고, 이미 등록되어 있으면 메타 정보를 최신 입력 값으로 갱신한다.
     * 동일 사용자-심볼 조합이 이미 존재하면 예외를 반환한다.</p>
     */
    @Transactional
    public SubscriptionItemResponse subscribe(String email, SubscribeRequest request) {
        UserAccount user = userAccountService.getByEmail(email);
        String symbol = request.symbol().trim().toUpperCase();

        Stock stock = stockRepository.findBySymbol(symbol)
                .map(found -> {
                    found.updateMeta(request.name().trim(), request.market().trim().toUpperCase());
                    return found;
                })
                .orElseGet(() -> stockRepository.save(Stock.builder()
                        .symbol(symbol)
                        .name(request.name().trim())
                        .market(request.market().trim().toUpperCase())
                        .build()));

        subscriptionRepository.findByUserIdAndStockSymbol(user.getId(), symbol)
                .ifPresent(sub -> {
                    throw new ApiException("Already subscribed to " + symbol);
                });

        subscriptionRepository.save(Subscription.builder().user(user).stock(stock).build());
        return new SubscriptionItemResponse(stock.getSymbol(), stock.getName(), stock.getMarket());
    }

    /**
     * 사용자의 특정 종목 구독을 해지한다.
     */
    @Transactional
    public void unsubscribe(String email, String symbol) {
        UserAccount user = userAccountService.getByEmail(email);
        String normalized = symbol.trim().toUpperCase();

        Subscription subscription = subscriptionRepository.findByUserIdAndStockSymbol(user.getId(), normalized)
                .orElseThrow(() -> new ApiException("Subscription not found for symbol: " + normalized));

        subscriptionRepository.delete(subscription);
    }
}
