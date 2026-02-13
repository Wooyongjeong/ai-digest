package com.github.wooyong.aidigest.subscription;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    @Query("select s from Subscription s join fetch s.stock where s.user.id = :userId order by s.stock.symbol")
    List<Subscription> findAllByUserIdWithStock(Long userId);

    @Query("select s from Subscription s where s.user.id = :userId and s.stock.symbol = :symbol")
    Optional<Subscription> findByUserIdAndStockSymbol(Long userId, String symbol);

    @Query("select distinct s.stock.symbol from Subscription s")
    List<String> findDistinctSubscribedSymbols();

    @Query("select distinct s.user.email from Subscription s where s.stock.symbol = :symbol")
    List<String> findDistinctUserEmailsBySymbol(String symbol);
}
