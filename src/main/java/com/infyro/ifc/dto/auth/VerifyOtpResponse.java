package com.infyro.ifc.dto.auth;

public record VerifyOtpResponse(
        String message,
        String resetToken,
        long expiresIn
) {
    @Override
    public String toString() {
        return "VerifyOtpResponse[resetToken=REDACTED]";
    }
}
