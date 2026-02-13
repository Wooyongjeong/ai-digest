package com.github.wooyong.aidigest.user;

import com.github.wooyong.aidigest.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserAccountService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * 신규 사용자를 생성한다.
     *
     * <p>이메일은 공백 제거 및 소문자 정규화를 수행한 뒤 중복 여부를 검증한다.
     * 저장 시 비밀번호는 평문이 아닌 해시 값(BCrypt)으로만 저장한다.</p>
     */
    @Transactional
    public UserAccount signup(String email, String rawPassword) {
        String normalizedEmail = email.trim().toLowerCase();
        if (userAccountRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException("Email already exists");
        }

        UserAccount user = UserAccount.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .build();
        return userAccountRepository.save(user);
    }

    /**
     * 이메일 기준 사용자 엔티티를 조회한다.
     */
    @Transactional(readOnly = true)
    public UserAccount getByEmail(String email) {
        return userAccountRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    /**
     * Spring Security 인증 과정에서 사용할 사용자 상세 정보를 생성한다.
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserAccount user = getByEmail(username);
        return User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(new SimpleGrantedAuthority("ROLE_USER"))
                .build();
    }
}
