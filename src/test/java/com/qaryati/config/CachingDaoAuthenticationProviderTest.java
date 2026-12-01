package com.qaryati.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CachingDaoAuthenticationProviderTest {

    private static final String EMAIL = "editor@qaryati.test";
    private static final String PASSWORD = "Correct-Password-1";

    /** BCrypt with the lowest cost, counting how often a password is checked. */
    private static final class CountingEncoder implements PasswordEncoder {
        private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(4);
        private final AtomicInteger matches = new AtomicInteger();

        @Override
        public String encode(CharSequence raw) {
            return bcrypt.encode(raw);
        }

        @Override
        public boolean matches(CharSequence raw, String encoded) {
            matches.incrementAndGet();
            return bcrypt.matches(raw, encoded);
        }
    }

    /** A clock the tests can move forward. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-11-29T10:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }
    }

    private final Map<String, UserDetails> users = new HashMap<>();
    private CountingEncoder encoder;
    private MutableClock clock;
    private CachingDaoAuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        encoder = new CountingEncoder();
        clock = new MutableClock();
        provider = new CachingDaoAuthenticationProvider(
                username -> {
                    UserDetails user = users.get(username);
                    if (user == null) {
                        throw new UsernameNotFoundException("User not found");
                    }
                    // a fresh copy every time, like the real service loading from the database
                    return User.withUserDetails(user).build();
                },
                Duration.ofMinutes(5),
                1_000,
                clock);
        provider.setPasswordEncoder(encoder);
        saveUser(PASSWORD, "EDITOR", true);
    }

    private void saveUser(String password, String role, boolean enabled) {
        users.put(EMAIL, User.withUsername(EMAIL)
                .password(encoder.encode(password))
                .authorities("ROLE_" + role)
                .disabled(!enabled)
                .build());
    }

    private Authentication login(String password) {
        return provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(EMAIL, password));
    }

    @Test
    void repeatedLoginWithSamePasswordChecksBcryptOnlyOnce() {
        for (int i = 0; i < 5; i++) {
            assertThat(login(PASSWORD).isAuthenticated()).isTrue();
        }

        assertThat(encoder.matches.get()).isEqualTo(1);
    }

    @Test
    void wrongPasswordIsRejectedEvenAfterASuccessfulLogin() {
        login(PASSWORD);

        assertThatThrownBy(() -> login("wrong-password"))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void failedChecksAreNeverCached() {
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> login("wrong-password"))
                    .isInstanceOf(BadCredentialsException.class);
        }

        // every wrong attempt went through BCrypt, so brute force stays slow
        assertThat(encoder.matches.get()).isEqualTo(3);
        assertThat(provider.cachedEntries()).isZero();
    }

    @Test
    void passwordChangeInvalidatesTheCachedCheck() {
        login(PASSWORD);

        saveUser("New-Password-2", "EDITOR", true);

        assertThatThrownBy(() -> login(PASSWORD))
                .isInstanceOf(BadCredentialsException.class);
        assertThat(login("New-Password-2").isAuthenticated()).isTrue();
    }

    @Test
    void disabledUserIsRejectedEvenWithACachedCheck() {
        login(PASSWORD);

        saveUser(PASSWORD, "EDITOR", false);

        assertThatThrownBy(() -> login(PASSWORD))
                .isInstanceOf(DisabledException.class);
    }

    @Test
    void roleChangeTakesEffectImmediately() {
        login(PASSWORD);

        saveUser(PASSWORD, "REVIEWER", true);

        assertThat(login(PASSWORD).getAuthorities())
                .extracting(Object::toString)
                .contains("ROLE_REVIEWER")
                .doesNotContain("ROLE_EDITOR");
    }

    @Test
    void cachedCheckExpiresAfterTheTimeToLive() {
        login(PASSWORD);
        clock.advance(Duration.ofMinutes(5).plusSeconds(1));

        login(PASSWORD);

        assertThat(encoder.matches.get()).isEqualTo(2);
    }

    @Test
    void cacheSizeIsBounded() {
        CachingDaoAuthenticationProvider small = new CachingDaoAuthenticationProvider(
                username -> User.withUsername(username)
                        .password(encoder.encode(PASSWORD))
                        .authorities("ROLE_EDITOR")
                        .build(),
                Duration.ofMinutes(5),
                2,
                clock);
        small.setPasswordEncoder(encoder);

        for (int i = 0; i < 5; i++) {
            small.authenticate(UsernamePasswordAuthenticationToken
                    .unauthenticated("user" + i + "@qaryati.test", PASSWORD));
        }

        assertThat(small.cachedEntries()).isLessThanOrEqualTo(2);
    }
}
