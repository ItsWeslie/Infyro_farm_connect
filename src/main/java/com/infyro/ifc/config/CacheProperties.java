package com.infyro.ifc.config;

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
 * Application cache settings, independent of the security bucket cache.
 */
@Getter
@Validated
@ConfigurationProperties(prefix = "app.cache")
public class CacheProperties {

    @Setter
    private boolean enabled = true;

    @Valid
    private final Settings overviewCards = new Settings(1_000, Duration.ofSeconds(60));

    @Valid
    private final Settings cropProgress = new Settings(1_000, Duration.ofSeconds(60));

    @Valid
    private final Settings expenseBreakdown = new Settings(1_000, Duration.ofSeconds(60));

    @Valid
    private final Settings recentActivity = new Settings(1_000, Duration.ofSeconds(30));

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Settings {

        @Positive
        private long maximumSize;

        @NotNull
        private Duration ttl;

        @AssertTrue(message = "cache TTL must be positive")
        public boolean isTtlPositive() {
            return ttl != null && !ttl.isZero() && !ttl.isNegative();
        }
    }
}
