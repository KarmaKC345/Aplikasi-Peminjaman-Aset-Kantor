package com.assetloan.auth.dto;

import java.time.Instant;

public record LoginResponse(String token, Instant expiresAt, UserProfile user) {
}
