package com.github.wooyong.aidigest.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.wooyong.aidigest.user.UserAccount;
import com.github.wooyong.aidigest.user.UserAccountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserAccountService userAccountService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthController authController;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void signupReturnsCreatedUser() {
        UserAccount created = UserAccount.builder().email("user@example.com").passwordHash("x").build();
        org.springframework.test.util.ReflectionTestUtils.setField(created, "id", 1L);

        when(userAccountService.signup("user@example.com", "password1234")).thenReturn(created);

        ResponseEntity<AuthUserResponse> response =
                authController.signup(new SignupRequest("user@example.com", "password1234"));

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(1L);
        assertThat(response.getBody().email()).isEqualTo("user@example.com");
    }

    @Test
    void loginStoresSecurityContextInSession() {
        Authentication auth = new UsernamePasswordAuthenticationToken("user@example.com", "N/A");
        UserAccount user = UserAccount.builder().email("user@example.com").passwordHash("x").build();
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", 10L);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(userAccountService.getByEmail("user@example.com")).thenReturn(user);

        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<AuthUserResponse> response =
                authController.login(new LoginRequest("USER@example.com", "password1234"), request);

        MockHttpSession session = (MockHttpSession) request.getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)).isNotNull();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().email()).isEqualTo("user@example.com");
    }

    @Test
    void meReturnsCurrentUser() {
        User principal = new User("me@example.com", "x", java.util.List.of(new SimpleGrantedAuthority("ROLE_USER")));
        UserAccount user = UserAccount.builder().email("me@example.com").passwordHash("x").build();
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", 3L);

        when(userAccountService.getByEmail("me@example.com")).thenReturn(user);

        ResponseEntity<AuthUserResponse> response = authController.me(principal);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(3L);
        assertThat(response.getBody().email()).isEqualTo("me@example.com");
    }

    @Test
    void logoutInvalidatesSession() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true);

        ResponseEntity<Void> response = authController.logout(request);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(userAccountService, org.mockito.Mockito.never()).getByEmail(any());
    }
}
