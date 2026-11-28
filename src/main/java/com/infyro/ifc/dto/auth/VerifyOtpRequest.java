package com.infyro.ifc.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyOtpRequest(

        @NotBlank(message = "Email must not be empty")
        @Email(
                regexp = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$",
                message = "Invalid email format"
        )
        @Size(max = 254, message = "Email is too long")
        String email,

        @NotBlank(message = "OTP must not be empty")
        @Pattern(
                regexp = "^[0-9]{6}$",
                message = "OTP must contain exactly 6 digits"
        )
        String otp

) {
    @Override
    public String toString() {
        return "VerifyOtpRequest[REDACTED]";
    }
}
