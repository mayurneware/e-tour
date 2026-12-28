package com.etour;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

@Service
class AccountTokens {
    private static final Duration LIFETIME = Duration.ofHours(8);
    private static final Pattern BEARER = Pattern.compile("Bearer ([A-Za-z0-9_-]{43})", Pattern.CASE_INSENSITIVE);
    private final SecureRandom random = new SecureRandom();
    private final AccountTokenRepository tokens;

    AccountTokens(AccountTokenRepository tokens) {
        this.tokens = tokens;
    }

    @Transactional
    Issued issue(CustomerAccount customer) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now();
        Instant expiresAt = now.plus(LIFETIME);
        tokens.save(new AccountToken(digest(token), customer, expiresAt));
        return new Issued(token, "Bearer", expiresAt);
    }

    @Transactional(readOnly = true)
    Optional<AccountIdentity> identify(String authorization) {
        return bearer(authorization).map(AccountTokens::digest).flatMap(tokens::findById)
                .filter(token -> token.expiresAt.isAfter(Instant.now()))
                .map(token -> new AccountIdentity(token.account.subject, token.account.displayName, token.account.email));
    }

    @Transactional
    void revoke(String authorization) {
        bearer(authorization).map(AccountTokens::digest).ifPresent(tokens::deleteById);
    }

    @Scheduled(fixedDelay = 3600000)
    @Transactional
    public void purgeExpired() {
        tokens.deleteExpired(Instant.now());
    }

    private static Optional<String> bearer(String authorization) {
        if (authorization == null) return Optional.empty();
        var matcher = BEARER.matcher(authorization);
        return matcher.matches() ? Optional.of(matcher.group(1)) : Optional.empty();
    }

    private static String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 is unavailable", unavailable);
        }
    }

    record Issued(String accessToken, String tokenType, Instant expiresAt) {}
}
