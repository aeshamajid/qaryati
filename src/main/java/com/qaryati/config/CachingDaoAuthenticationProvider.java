package com.qaryati.config;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * HTTP Basic sends the password with every request, so the default provider
 * runs BCrypt on every request. Load tests showed that BCrypt took 99% of the
 * request-thread CPU time for authenticated requests (see
 * performance/optimization-results.md).
 *
 * <p>This provider remembers a successful password check for a short time and
 * skips BCrypt when the same user sends the same password again. Only the
 * password check is cached:
 * <ul>
 *   <li>the user is still loaded from the database on every request, so a
 *       disabled account or a changed role takes effect immediately;</li>
 *   <li>an entry is only used while the stored password hash is unchanged, so
 *       a password change invalidates it;</li>
 *   <li>failed checks are never cached, so wrong passwords always go through
 *       BCrypt and brute force stays slow;</li>
 *   <li>the presented password is never stored. The cache keeps an HMAC-SHA256
 *       of it with a random key that exists only in memory.</li>
 * </ul>
 */
public class CachingDaoAuthenticationProvider extends DaoAuthenticationProvider {

    static final Duration DEFAULT_TTL = Duration.ofMinutes(5);
    static final int DEFAULT_MAX_ENTRIES = 1_000;

    private final Map<String, CachedCheck> cache = new ConcurrentHashMap<>();
    private final byte[] hmacKey = new byte[32];
    private final Duration ttl;
    private final int maxEntries;
    private final Clock clock;

    public CachingDaoAuthenticationProvider(UserDetailsService userDetailsService) {
        this(userDetailsService, DEFAULT_TTL, DEFAULT_MAX_ENTRIES, Clock.systemUTC());
    }

    CachingDaoAuthenticationProvider(
            UserDetailsService userDetailsService,
            Duration ttl,
            int maxEntries,
            Clock clock) {

        super(userDetailsService);
        this.ttl = ttl;
        this.maxEntries = maxEntries;
        this.clock = clock;
        new SecureRandom().nextBytes(hmacKey);
    }

    @Override
    protected void additionalAuthenticationChecks(
            UserDetails userDetails,
            UsernamePasswordAuthenticationToken authentication)
            throws AuthenticationException {

        Object credentials = authentication.getCredentials();
        if (credentials == null) {
            // Let the parent produce its standard "bad credentials" error
            super.additionalAuthenticationChecks(userDetails, authentication);
            return;
        }

        String username = userDetails.getUsername();
        String storedHash = userDetails.getPassword();
        byte[] digest = hmac(credentials.toString());
        Instant now = clock.instant();

        CachedCheck cached = cache.get(username);
        if (cached != null
                && cached.expiresAt().isAfter(now)
                && cached.storedHash().equals(storedHash)
                && MessageDigest.isEqual(cached.passwordDigest(), digest)) {
            return;
        }

        try {
            super.additionalAuthenticationChecks(userDetails, authentication);
        } catch (BadCredentialsException e) {
            cache.remove(username);
            throw e;
        }

        if (cache.size() >= maxEntries) {
            cache.clear();
        }
        cache.put(username, new CachedCheck(storedHash, digest, now.plus(ttl)));
    }

    int cachedEntries() {
        return cache.size();
    }

    private byte[] hmac(String password) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
            return mac.doFinal(password.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }

    private record CachedCheck(String storedHash, byte[] passwordDigest, Instant expiresAt) {
    }
}
