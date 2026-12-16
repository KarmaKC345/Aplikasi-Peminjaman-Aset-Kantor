package com.assetloan.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assetloan.common.exception.TooManyRequestsException;
import com.assetloan.config.LoginProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    private static final Duration LOCK = Duration.ofMinutes(15);
    private static final String IP = "10.0.0.1";

    /** Jam yang bisa dimajukan dalam test. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-16T02:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptService service = new LoginAttemptService(new LoginProperties(5, LOCK), clock);

    private void fail(String username, String ip, int times) {
        for (int i = 0; i < times; i++) {
            service.recordFailure(username, ip);
        }
    }

    @Test
    void locksAfterMaxFailures() {
        fail("admin", IP, 4);
        assertThatCode(() -> service.ensureNotLocked("admin", IP)).doesNotThrowAnyException();

        fail("admin", IP, 1);
        assertThatThrownBy(() -> service.ensureNotLocked("Admin ", IP)).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void lockFromOneIpDoesNotLockOutTheSameUserElsewhere() {
        fail("admin", "203.0.113.9", 5);

        assertThatCode(() -> service.ensureNotLocked("admin", IP)).doesNotThrowAnyException();
    }

    @Test
    void lockExpiresAfterLockDuration() {
        fail("admin", IP, 5);
        clock.advance(LOCK);

        assertThatCode(() -> service.ensureNotLocked("admin", IP)).doesNotThrowAnyException();
    }

    @Test
    void failuresOutsideTheWindowDoNotAccumulate() {
        fail("admin", IP, 4);
        clock.advance(LOCK.plusSeconds(1));
        fail("admin", IP, 4);

        assertThatCode(() -> service.ensureNotLocked("admin", IP)).doesNotThrowAnyException();
    }

    @Test
    void successClearsFailures() {
        fail("admin", IP, 4);
        service.recordSuccess("admin", IP);
        fail("admin", IP, 4);

        assertThatCode(() -> service.ensureNotLocked("admin", IP)).doesNotThrowAnyException();
    }

    @Test
    void expiredEntriesArePurgedSoTheMapDoesNotGrowForever() {
        for (int i = 0; i < 100; i++) {
            service.recordFailure("random-user-" + i, IP);
        }
        assertThat(service.trackedEntries()).isEqualTo(100);

        clock.advance(LOCK.plusSeconds(1));
        service.recordFailure("one-more", IP);

        assertThat(service.trackedEntries()).isEqualTo(1);
    }
}
