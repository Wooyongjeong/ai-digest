package com.github.wooyong.aidigest.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.wooyong.aidigest.common.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserAccountService userAccountService;

    private UserAccount user;

    @BeforeEach
    void setUp() {
        user = UserAccount.builder()
                .email("user@example.com")
                .passwordHash("encoded-password")
                .build();
    }

    @Test
    void signupSavesNormalizedEmailAndEncodedPassword() {
        when(userAccountRepository.existsByEmail("user@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password1234")).thenReturn("encoded-password");
        when(userAccountRepository.save(org.mockito.ArgumentMatchers.any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAccount created = userAccountService.signup("  USER@EXAMPLE.COM ", "password1234");

        assertThat(created.getEmail()).isEqualTo("user@example.com");
        assertThat(created.getPasswordHash()).isEqualTo("encoded-password");
        verify(userAccountRepository).save(org.mockito.ArgumentMatchers.any(UserAccount.class));
    }

    @Test
    void signupThrowsWhenEmailExists() {
        when(userAccountRepository.existsByEmail("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userAccountService.signup("user@example.com", "password1234"))
                .isInstanceOf(ApiException.class)
                .hasMessage("Email already exists");
    }

    @Test
    void getByEmailThrowsWhenNotFound() {
        when(userAccountRepository.findByEmail("none@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userAccountService.getByEmail("none@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("User not found");
    }

    @Test
    void loadUserByUsernameBuildsSpringUser() {
        when(userAccountRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        UserDetails userDetails = userAccountService.loadUserByUsername("user@example.com");

        assertThat(userDetails.getUsername()).isEqualTo("user@example.com");
        assertThat(userDetails.getPassword()).isEqualTo("encoded-password");
        assertThat(userDetails.getAuthorities())
                .extracting("authority")
                .contains("ROLE_USER");
    }
}
