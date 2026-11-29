package com.infyro.ifc.security.ratelimit;

import com.infyro.ifc.enums.RateLimitPolicy;

import java.util.Objects;

/**
 * Identifies a bucket by policy and caller scope, without exposing its
 * potentially sensitive subject in diagnostics.
 */
public record BucketKey(RateLimitPolicy policy, String subject) {

    public BucketKey {
        Objects.requireNonNull(policy, "policy");
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("Bucket subject must not be blank");
        }
    }

    @Override
    public String toString() {
        return "BucketKey[policy=" + policy + ", subject=REDACTED]";
    }
}
