package com.infyro.ifc.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NewPasswordRequest(

        @NotBlank(message = "Reset token must not be empty")
        @Pattern(
                regexp = "^[A-Za-z0-9_-]{43}$",
                message = "Invalid reset token format"
        )
        String resetToken,

        @NotBlank(message = "New password must not be empty")
        @Size(
                min = 8,
                max = 72,
                message = "Password must contain between 8 and 72 characters"
        )
        @Pattern(
                regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[!@#$%^&*()])[A-Za-z\\d!@#$%^&*()]{8,72}$",
                message = "Password must contain at least one uppercase letter, "
                        + "one lowercase letter, one number, and one special character"
        )
        String newPassword,

        @NotBlank(message = "Confirm password must not be empty")
        @Size(max = 72, message = "Confirm password is too long")
        String confirmPassword

) {
    @Override
    public String toString() {
        return "NewPasswordRequest[REDACTED]";
    }
}
