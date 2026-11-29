package com.infyro.ifc.security.ratelimit;

import com.infyro.ifc.config.RateLimitProperties;
import com.infyro.ifc.enums.RateLimitPolicy;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.TimeMeter;

import java.util.Objects;

/**
 * Creates independent, initially full Bucket4j buckets from configured policies.
 */
public class BucketFactory {

    private final RateLimitProperties properties;
    private final TimeMeter timeMeter;

    public BucketFactory(RateLimitProperties properties) {
        this(properties, null);
    }

    // Optional clock for deterministic refill tests.
    BucketFactory(RateLimitProperties properties, TimeMeter timeMeter) {
        this.properties = Objects.requireNonNull(properties);
        this.timeMeter = timeMeter;
    }

    public Bucket create(RateLimitPolicy policy) {
        RateLimitProperties.Limit limit = properties.getPolicy(policy);
        var builder = Bucket.builder();
        if (timeMeter != null) {
            builder.withCustomTimePrecision(timeMeter);
        }
        return builder
                .addLimit(bandwidth -> bandwidth
                        .capacity(limit.getCapacity())
                        .refillIntervally(limit.getCapacity(), limit.getPeriod()))
                .build();
    }
}
