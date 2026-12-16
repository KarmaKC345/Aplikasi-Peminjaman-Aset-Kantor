package com.assetloan.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Satu sumber waktu untuk seluruh aplikasi. "Hari ini" selalu dihitung di zona kantor,
 * bukan zona server, dan bisa diganti di test agar aturan tanggal teruji deterministik.
 */
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock(@Value("${app.timezone}") String timezone) {
        return Clock.system(ZoneId.of(timezone));
    }
}
