package com.assetloan.config;

import com.assetloan.asset.Asset;
import com.assetloan.asset.AssetRepository;
import com.assetloan.asset.AssetStatus;
import com.assetloan.user.Role;
import com.assetloan.user.User;
import com.assetloan.user.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mengisi akun demo dan aset contoh saat database masih kosong. Password di-hash dengan
 * {@link PasswordEncoder} yang sama dengan yang dipakai login, jadi tidak ada hash yang ditulis tangan.
 * Matikan dengan {@code app.seed.enabled=false}.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final AssetRepository assetRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DataSeeder(UserRepository userRepository, AssetRepository assetRepository,
                      PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.assetRepository = assetRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (userRepository.count() == 0) {
            userRepository.saveAll(List.of(
                    new User("admin", passwordEncoder.encode("admin123"), "Administrator", Role.ADMIN, now),
                    new User("budi", passwordEncoder.encode("user123"), "Budi Santoso", Role.USER, now),
                    new User("siti", passwordEncoder.encode("user123"), "Siti Rahayu", Role.USER, now)));
            log.info("Seed: 3 akun demo dibuat (admin, budi, siti)");
        }
        if (assetRepository.count() == 0) {
            assetRepository.saveAll(List.of(
                    new Asset("LPT-001", "Laptop Dell Latitude 5440", "Laptop", AssetStatus.AVAILABLE, now),
                    new Asset("LPT-002", "MacBook Air M3 13\"", "Laptop", AssetStatus.AVAILABLE, now),
                    new Asset("PRJ-001", "Proyektor Epson EB-X51", "Proyektor", AssetStatus.AVAILABLE, now),
                    new Asset("CAM-001", "Kamera Sony Alpha A7 IV", "Kamera", AssetStatus.AVAILABLE, now),
                    new Asset("CAM-002", "Kamera Canon EOS R50", "Kamera", AssetStatus.UNAVAILABLE, now),
                    new Asset("AUD-001", "Mic Rode Wireless GO II", "Audio", AssetStatus.AVAILABLE, now)));
            log.info("Seed: 6 aset contoh dibuat");
        }
    }
}
