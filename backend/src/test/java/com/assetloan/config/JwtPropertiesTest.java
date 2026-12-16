package com.assetloan.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    private static final Duration HOUR = Duration.ofHours(1);

    @Test
    void blankSecretIsReplacedByARandomOne() {
        String first = new JwtProperties("", HOUR).secret();
        String second = new JwtProperties(null, HOUR).secret();

        assertThat(first.getBytes(StandardCharsets.UTF_8)).hasSizeGreaterThanOrEqualTo(32);
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void configuredSecretIsKept() {
        String secret = "a-configured-secret-that-is-long-enough";
        assertThat(new JwtProperties(secret, HOUR).secret()).isEqualTo(secret);
    }

    @Test
    void tooShortSecretIsRejected() {
        assertThatThrownBy(() -> new JwtProperties("short", HOUR)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void nonPositiveExpirationIsRejected() {
        assertThatThrownBy(() -> new JwtProperties("", Duration.ZERO)).isInstanceOf(IllegalStateException.class);
    }
}
