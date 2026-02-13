package com.github.wooyong.aidigest.newsletter;

import com.github.wooyong.aidigest.config.AppSchedulerProperties;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NewsletterScheduler {

    private final NewsletterDispatchService newsletterDispatchService;
    private final AppSchedulerProperties schedulerProperties;

    /**
     * 매일 아침 배치 시점에 구독 종목별 생성 요청 이벤트를 발행한다.
     * 날짜 계산은 설정된 타임존(`app.scheduler.timezone`) 기준으로 수행한다.
     */
    @Scheduled(cron = "${app.scheduler.morning-cron}", zone = "${app.scheduler.timezone}")
    public void scheduleMorningDigest() {
        LocalDate targetDate = LocalDate.now(ZoneId.of(schedulerProperties.timezone()));
        newsletterDispatchService.publishGenerateRequests(targetDate);
    }
}
