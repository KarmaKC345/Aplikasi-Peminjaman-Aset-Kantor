package com.assetloan.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.login")
public record LoginProperties(int maxAttempts, Duration lockDuration) {
}
