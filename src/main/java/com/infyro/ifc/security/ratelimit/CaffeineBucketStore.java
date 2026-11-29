package com.infyro.ifc.security.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import com.infyro.ifc.config.RateLimitProperties;
import com.infyro.ifc.enums.RateLimitPolicy;
import io.github.bucket4j.Bucket;

import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;

/**
 * Dedicated local security cache; not managed by the application CacheManager.
 */
public class CaffeineBucketStore implements BucketStore {

    private static final Duration MINIMUM_IDLE_EXPIRATION = Duration.ofHours(2);

    private final BucketFactory factory;
    private final Cache<BucketKey, Bucket> buckets;

    public CaffeineBucketStore(
            BucketFactory factory,
            RateLimitProperties properties
    ) {
        this(factory, properties, Ticker.systemTicker());
    }

    // Injectable monotonic clock for deterministic cache-expiration tests.
    CaffeineBucketStore(
            BucketFactory factory,
            RateLimitProperties properties,
            Ticker ticker
    ) {
        this.factory = Objects.requireNonNull(factory);
        Duration idleExpiration = Arrays.stream(RateLimitPolicy.values())
                .map(properties::getPolicy)
                .map(RateLimitProperties.Limit::getPeriod)
                .reduce(MINIMUM_IDLE_EXPIRATION,
                        (first, second) -> first.compareTo(second) >= 0 ? first : second);

        this.buckets = Caffeine.newBuilder()
                .maximumSize(properties.getMaximumBuckets())
                .expireAfterAccess(idleExpiration)
                .ticker(ticker)
                .build();
    }

    @Override
    public Bucket getOrCreate(BucketKey key) {
        return buckets.get(key, bucketKey -> factory.create(bucketKey.policy()));
    }
}
