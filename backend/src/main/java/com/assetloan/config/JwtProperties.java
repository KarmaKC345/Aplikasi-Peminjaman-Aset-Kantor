package com.assetloan.config;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param secret kunci HMAC untuk menandatangani JWT. Bila kosong, dibuat acak saat startup: aman untuk
 *               lokal (tidak ada kunci yang bisa ditebak), dengan konsekuensi token lama tidak berlaku
 *               lagi setelah restart. Set {@code JWT_SECRET} agar token bertahan antar-restart.
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration expiration) {

    /** HS256 membutuhkan kunci minimal 256 bit. */
    private static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            secret = randomSecret();
            LoggerFactory.getLogger(JwtProperties.class).warn(
                    "JWT_SECRET tidak diset: memakai kunci acak. Token akan tidak berlaku setelah restart.");
        } else if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret minimal " + MIN_SECRET_BYTES + " byte");
        }
        if (expiration == null || expiration.isNegative() || expiration.isZero()) {
            throw new IllegalStateException("app.jwt.expiration wajib bernilai positif");
        }
    }

    private static String randomSecret() {
        byte[] bytes = new byte[MIN_SECRET_BYTES * 2];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
