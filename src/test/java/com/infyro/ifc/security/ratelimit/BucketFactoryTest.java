package com.infyro.ifc.security.ratelimit;

import com.infyro.ifc.config.RateLimitProperties;
import com.infyro.ifc.enums.RateLimitPolicy;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.TimeMeter;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class BucketFactoryTest {

    @Test
    void eachPolicyCreatesAnInitiallyFullBucket() {
        RateLimitProperties properties = new RateLimitProperties();
        BucketFactory factory = new BucketFactory(properties);

        for (RateLimitPolicy policy : RateLimitPolicy.values()) {
            Bucket bucket = factory.create(policy);
            int capacity = properties.getPolicy(policy).getCapacity();

            assertEquals(capacity, bucket.getAvailableTokens());
            assertTrue(bucket.tryConsume(capacity));
            assertFalse(bucket.tryConsume(1));
        }
    }

    @Test
    void intervalRefillRestoresCapacityOnlyAtTheConfiguredBoundary() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.getSignup().setCapacity(3);
        properties.getSignup().setPeriod(Duration.ofSeconds(10));
        AtomicLong nanos = new AtomicLong();
        TimeMeter meter = new TimeMeter() {
            @Override
            public long currentTimeNanos() {
                return nanos.get();
            }

            @Override
            public boolean isWallClockBased() {
                return false;
            }
        };
        Bucket bucket = new BucketFactory(properties, meter)
                .create(RateLimitPolicy.SIGNUP);

        assertTrue(bucket.tryConsume(3));
        nanos.set(Duration.ofSeconds(9).toNanos());
        assertFalse(bucket.tryConsume(1));
        nanos.set(Duration.ofSeconds(10).toNanos());
        assertEquals(3, bucket.getAvailableTokens());
        assertTrue(bucket.tryConsume(3));
        assertFalse(bucket.tryConsume(1));
    }

    @Test
    void configuredCapacityIsUsedAndBucketsHaveIndependentState() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.getLogin().setCapacity(8);
        properties.getLogin().setPeriod(Duration.ofMinutes(20));
        BucketFactory factory = new BucketFactory(properties);

        Bucket first = factory.create(RateLimitPolicy.LOGIN);
        Bucket second = factory.create(RateLimitPolicy.LOGIN);

        assertNotSame(first, second);
        assertTrue(first.tryConsume(8));
        assertFalse(first.tryConsume(1));
        assertEquals(8, second.getAvailableTokens());
    }
}
