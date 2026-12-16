package com.assetloan.auth;

import com.assetloan.common.exception.TooManyRequestsException;
import com.assetloan.config.LoginProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Menahan brute force: setelah {@code maxAttempts} kegagalan dalam jendela {@code lockDuration},
 * kombinasi username + IP dikunci selama {@code lockDuration}.
 *
 * <p>Dikunci per username <em>dan</em> IP, agar penyerang dari mesin lain tidak bisa sengaja
 * mengunci akun sah (misalnya admin). Entri yang kedaluwarsa dibuang setiap ada kegagalan baru,
 * sehingga ukuran map dibatasi oleh laju percobaan dalam satu jendela waktu, bukan tumbuh selamanya.
 */
@Service
public class LoginAttemptService {

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final LoginProperties properties;
    private final Clock clock;

    public LoginAttemptService(LoginProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void ensureNotLocked(String username, String clientIp) {
        Attempts current = attempts.get(key(username, clientIp));
        Instant now = clock.instant();
        if (current != null && current.isLockedAt(now)) {
            long minutes = Math.max(1, Duration.between(now, current.lockedUntil()).toMinutes());
            throw new TooManyRequestsException(
                    "Terlalu banyak percobaan login gagal. Coba lagi dalam " + minutes + " menit");
        }
    }

    public void recordFailure(String username, String clientIp) {
        Instant now = clock.instant();
        attempts.values().removeIf(a -> a.isExpiredAt(now, properties.lockDuration()));
        attempts.compute(key(username, clientIp), (k, current) -> {
            int failures = current == null ? 1 : current.failures() + 1;
            Instant windowStart = current == null ? now : current.windowStart();
            Instant lockedUntil = failures >= properties.maxAttempts() ? now.plus(properties.lockDuration()) : null;
            return new Attempts(failures, windowStart, lockedUntil);
        });
    }

    public void recordSuccess(String username, String clientIp) {
        attempts.remove(key(username, clientIp));
    }

    /** Jumlah entri yang sedang dilacak; untuk test. */
    int trackedEntries() {
        return attempts.size();
    }

    private static String key(String username, String clientIp) {
        return username.trim().toLowerCase(Locale.ROOT) + '|' + clientIp;
    }

    private record Attempts(int failures, Instant windowStart, Instant lockedUntil) {

        boolean isLockedAt(Instant now) {
            return lockedUntil != null && now.isBefore(lockedUntil);
        }

        /** Kunci sudah lewat, atau jendela hitungan kegagalan sudah lewat tanpa terkunci. */
        boolean isExpiredAt(Instant now, Duration window) {
            return lockedUntil != null
                    ? !now.isBefore(lockedUntil)
                    : !now.isBefore(windowStart.plus(window));
        }
    }
}
