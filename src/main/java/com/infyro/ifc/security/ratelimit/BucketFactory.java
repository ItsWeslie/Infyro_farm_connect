package com.infyro.ifc.security.ratelimit;

import com.infyro.ifc.config.RateLimitProperties;
import com.infyro.ifc.enums.RateLimitPolicy;
import io.github.bucket4j.Bucket;

import java.util.Objects;

/**
 * Creates independent, initially full Bucket4j buckets from configured policies.
 */
public class BucketFactory {

    private final RateLimitProperties properties;

    public BucketFactory(RateLimitProperties properties) {
        this.properties = Objects.requireNonNull(properties);
    }

    public Bucket create(RateLimitPolicy policy) {
        RateLimitProperties.Limit limit = properties.getPolicy(policy);
        return Bucket.builder()
                .addLimit(bandwidth -> bandwidth
                        .capacity(limit.getCapacity())
                        .refillIntervally(limit.getCapacity(), limit.getPeriod()))
                .build();
    }
}
