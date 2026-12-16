package com.assetloan.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/**
 * Denylist token yang sudah logout, berdasarkan claim {@code jti}.
 *
 * <p>Tanpa ini, JWT tetap sah sampai kedaluwarsa walau pengguna sudah logout. Entri hanya disimpan
 * sampai token aslinya kedaluwarsa, jadi ukurannya terbatas. Disimpan di memori: cukup untuk satu
 * instance lokal; untuk banyak instance, pindahkan ke Redis atau tabel database.
 */
@Service
public class TokenRevocationService implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error REVOKED =
            new OAuth2Error("invalid_token", "Token sudah tidak berlaku", null);

    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();
    private final Clock clock;

    public TokenRevocationService(Clock clock) {
        this.clock = clock;
    }

    public void revoke(Jwt jwt) {
        Instant now = clock.instant();
        revoked.values().removeIf(expiry -> expiry.isBefore(now));
        if (jwt.getId() != null && jwt.getExpiresAt() != null) {
            revoked.put(jwt.getId(), jwt.getExpiresAt());
        }
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        return jwt.getId() != null && revoked.containsKey(jwt.getId())
                ? OAuth2TokenValidatorResult.failure(REVOKED)
                : OAuth2TokenValidatorResult.success();
    }
}
