package com.infyro.ifc.service.passwordreset;

import java.time.Instant;

public record PasswordResetEmailEvent(
        String email,
        String otp,
        Instant expiresAt,
        long validitySeconds
) {
    @Override
    public String toString() {
        return "PasswordResetEmailEvent[REDACTED]";
    }
}
