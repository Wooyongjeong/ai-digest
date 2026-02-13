package com.github.wooyong.aidigest.newsletter;

import static org.mockito.Mockito.verify;

import com.github.wooyong.aidigest.config.AppSchedulerProperties;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NewsletterSchedulerTest {

    @Mock
    private NewsletterDispatchService newsletterDispatchService;

    @Mock
    private AppSchedulerProperties schedulerProperties;

    @InjectMocks
    private NewsletterScheduler newsletterScheduler;

    @Test
    void scheduleMorningDigestUsesConfiguredTimezoneDate() {
        whenTimezone("Asia/Seoul");

        newsletterScheduler.scheduleMorningDigest();

        ArgumentCaptor<LocalDate> captor = ArgumentCaptor.forClass(LocalDate.class);
        verify(newsletterDispatchService).publishGenerateRequests(captor.capture());
        LocalDate expected = LocalDate.now(ZoneId.of("Asia/Seoul"));
        org.assertj.core.api.Assertions.assertThat(captor.getValue()).isEqualTo(expected);
    }

    private void whenTimezone(String timezone) {
        org.mockito.Mockito.when(schedulerProperties.timezone()).thenReturn(timezone);
    }
}
