package com.github.wooyong.aidigest.newsletter;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsletterRepository extends JpaRepository<Newsletter, Long> {

    Optional<Newsletter> findByStockSymbolAndTargetDate(String stockSymbol, LocalDate targetDate);
}
