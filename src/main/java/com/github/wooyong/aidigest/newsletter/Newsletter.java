package com.github.wooyong.aidigest.newsletter;

import com.github.wooyong.aidigest.stock.Stock;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "newsletters",
        uniqueConstraints = @UniqueConstraint(name = "uk_newsletter_stock_date", columnNames = {"stock_id", "target_date"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Newsletter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stock_id", nullable = false)
    private Stock stock;

    @Column(nullable = false)
    private LocalDate targetDate;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(columnDefinition = "TEXT")
    private String sourcePayload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NewsletterStatus status;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    @Builder
    public Newsletter(Stock stock, LocalDate targetDate, String subject, String content, String sourcePayload,
            NewsletterStatus status) {
        this.stock = stock;
        this.targetDate = targetDate;
        this.subject = subject;
        this.content = content;
        this.sourcePayload = sourcePayload;
        this.status = status;
    }

    public void markSent() {
        this.status = NewsletterStatus.SENT;
    }

    public void markFailed() {
        this.status = NewsletterStatus.FAILED;
    }

    public void replaceGenerated(String subject, String content, String sourcePayload) {
        this.subject = subject;
        this.content = content;
        this.sourcePayload = sourcePayload;
        this.status = NewsletterStatus.GENERATED;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}
