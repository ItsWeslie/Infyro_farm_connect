package com.infyro.ifc.security.ratelimit;

import com.infyro.ifc.config.RateLimitProperties;
import com.infyro.ifc.enums.RateLimitPolicy;
import io.github.bucket4j.Bucket;
import org.junit.jupiter.api.Test;

import java.time.Duration;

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
