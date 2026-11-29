package com.infyro.ifc.cache;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Owner-scoped and date-scoped dashboard cache key. Use the authenticated
 * principal's exact email, matching the existing ownership queries.
 */
public record OverviewCacheKey(String ownerEmail, LocalDate date) {

    public OverviewCacheKey {
        if (ownerEmail == null || ownerEmail.isBlank()) {
            throw new IllegalArgumentException("Owner email is required");
        }
        Objects.requireNonNull(date, "date");
    }

    public static OverviewCacheKey today(String ownerEmail) {
        return new OverviewCacheKey(ownerEmail, LocalDate.now());
    }

    @Override
    public String toString() {
        return "OverviewCacheKey[ownerEmail=REDACTED, date=" + date + "]";
    }
}
