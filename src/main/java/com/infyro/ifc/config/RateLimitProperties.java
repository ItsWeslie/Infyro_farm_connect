package com.infyro.ifc.config;

import com.infyro.ifc.enums.RateLimitPolicy;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Externally configurable rate limits with defaults matching the existing API.
 * Each policy has its own capacity and refill interval.
 */
@Getter
@Validated
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    /**
     * Maximum number of security buckets held by the local cache.
     */
    @Positive
    @Setter
    private long maximumBuckets = 100_000;


    @Valid
    private final Limit login =
            new Limit(5, Duration.ofMinutes(15));

    @Valid
    private final Limit signup =
            new Limit(5, Duration.ofMinutes(60));

    @Valid
    private final Limit refresh =
            new Limit(30, Duration.ofMinutes(60));

    @Valid
    private final Limit forgotPasswordIp =
            new Limit(10, Duration.ofMinutes(60));

    @Valid
    private final Limit forgotPasswordEmail =
            new Limit(3, Duration.ofMinutes(15));

    @Valid
    private final Limit verifyOtpIp =
            new Limit(20, Duration.ofMinutes(15));

    @Valid
    private final Limit verifyOtpEmail =
            new Limit(10, Duration.ofMinutes(15));

    @Valid
    private final Limit resetPasswordIp =
            new Limit(10, Duration.ofMinutes(15));

    @Valid
    private final Limit resetPasswordToken =
            new Limit(5, Duration.ofMinutes(15));

    @Valid
    private final Limit contactIp =
            new Limit(5, Duration.ofHours(1));

    @Valid
    private final Limit contactEmail =
            new Limit(3, Duration.ofHours(1));

    @Valid
    private final Limit contactGlobal =
            new Limit(20, Duration.ofHours(1));

    public Limit getPolicy(RateLimitPolicy policy) {
        return switch (policy) {
            case LOGIN -> login;
            case SIGNUP -> signup;
            case REFRESH -> refresh;
            case FORGOT_PASSWORD_IP -> forgotPasswordIp;
            case FORGOT_PASSWORD_EMAIL -> forgotPasswordEmail;
            case VERIFY_OTP_IP -> verifyOtpIp;
            case VERIFY_OTP_EMAIL -> verifyOtpEmail;
            case RESET_PASSWORD_IP -> resetPasswordIp;
            case RESET_PASSWORD_TOKEN -> resetPasswordToken;
            case CONTACT_IP -> contactIp;
            case CONTACT_EMAIL -> contactEmail;
            case CONTACT_GLOBAL -> contactGlobal;
        };
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Limit {

        @Positive
        private int capacity;

        @NotNull
        private Duration period;

        @AssertTrue(message = "rate-limit period must be positive")
        public boolean isPeriodPositive() {
            return period != null && !period.isZero() && !period.isNegative();
        }
    }
}
