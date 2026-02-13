package com.github.wooyong.aidigest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.wooyong.aidigest.newsletter.GenerateNewsletterRequestEvent;
import com.github.wooyong.aidigest.newsletter.NewsletterEventPublisher;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.session.SessionAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiE2ETest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NewsletterEventPublisher newsletterEventPublisher;

    @Test
    void signupLoginSubscribeListFlowWorks() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String password = "password1234";

        MockHttpSession session = signupAndLogin(email, password);

        mockMvc.perform(post("/api/v1/subscriptions")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "symbol": "AAPL",
                                  "name": "Apple Inc.",
                                  "market": "NASDAQ"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("AAPL"));

        mockMvc.perform(post("/api/v1/subscriptions")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "symbol": "TSLA",
                                  "name": "Tesla Inc.",
                                  "market": "NASDAQ"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("TSLA"));

        mockMvc.perform(get("/api/v1/subscriptions").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].symbol", containsInAnyOrder("AAPL", "TSLA")));
    }

    @Test
    void triggerPublishesGenerateEventsForDistinctSymbols() throws Exception {
        String password = "password1234";

        MockHttpSession user1Session = signupAndLogin("user1-" + UUID.randomUUID() + "@example.com", password);
        MockHttpSession user2Session = signupAndLogin("user2-" + UUID.randomUUID() + "@example.com", password);

        subscribe(user1Session, "AAPL", "Apple Inc.", "NASDAQ");
        subscribe(user1Session, "TSLA", "Tesla Inc.", "NASDAQ");
        subscribe(user2Session, "AAPL", "Apple Inc.", "NASDAQ");

        clearInvocations(newsletterEventPublisher);

        mockMvc.perform(post("/api/v1/admin/newsletters/trigger")
                        .session(user1Session)
                        .param("date", "2026-02-13"))
                .andExpect(status().isOk())
                .andExpect(content().string("Published generate requests for 2 symbols"));

        ArgumentCaptor<GenerateNewsletterRequestEvent> captor =
                ArgumentCaptor.forClass(GenerateNewsletterRequestEvent.class);

        verify(newsletterEventPublisher, times(2)).publishGenerateRequest(captor.capture());

        Set<String> publishedSymbols = captor.getAllValues().stream()
                .map(GenerateNewsletterRequestEvent::stockSymbol)
                .collect(Collectors.toSet());

        assertThat(publishedSymbols).containsExactlyInAnyOrder("AAPL", "TSLA");
        assertThat(captor.getAllValues())
                .extracting(GenerateNewsletterRequestEvent::targetDate)
                .allMatch(date -> date.equals(LocalDate.parse("2026-02-13")));
    }

    private MockHttpSession signupAndLogin(String email, String password) throws Exception {
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andReturn();

        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private void subscribe(MockHttpSession session, String symbol, String name, String market) throws Exception {
        mockMvc.perform(post("/api/v1/subscriptions")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "symbol": "%s",
                                  "name": "%s",
                                  "market": "%s"
                                }
                                """.formatted(symbol, name, market)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value(symbol));
    }
}
