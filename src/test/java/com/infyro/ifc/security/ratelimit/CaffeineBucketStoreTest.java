package com.infyro.ifc.security.ratelimit;

import com.infyro.ifc.config.RateLimitProperties;
import com.infyro.ifc.enums.RateLimitPolicy;
import io.github.bucket4j.Bucket;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class CaffeineBucketStoreTest {

    private final RateLimitProperties properties = new RateLimitProperties();
    private final AtomicLong clock = new AtomicLong();

    private BucketStore store() {
        return new CaffeineBucketStore(
                new BucketFactory(properties), properties, clock::get);
    }

    @Test
    void sameKeySharesBucketState() {
        BucketStore store = store();
        BucketKey key = new BucketKey(RateLimitPolicy.LOGIN, "subject");

        Bucket first = store.getOrCreate(key);
        assertTrue(first.tryConsume(1));
        Bucket second = store.getOrCreate(key);

        assertSame(first, second);
        assertEquals(4, second.getAvailableTokens());
    }

    @Test
    void differentPoliciesAndSubjectsAreIndependent() {
        BucketStore store = store();
        Bucket first = store.getOrCreate(new BucketKey(RateLimitPolicy.LOGIN, "a"));

        assertTrue(first.tryConsume(5));
        assertFalse(first.tryConsume(1));
        assertEquals(5, store.getOrCreate(
                new BucketKey(RateLimitPolicy.LOGIN, "b")).getAvailableTokens());
        assertEquals(5, store.getOrCreate(
                new BucketKey(RateLimitPolicy.SIGNUP, "a")).getAvailableTokens());
    }

    @Test
    void concurrentLookupsShareOneBucket() throws Exception {
        BucketStore store = store();
        BucketKey key = new BucketKey(RateLimitPolicy.LOGIN, "subject");

        try (var executor = Executors.newFixedThreadPool(8)) {
            var tasks = new ArrayList<Callable<Bucket>>();
            for (int i = 0; i < 32; i++) {
                tasks.add(() -> store.getOrCreate(key));
            }

            var results = executor.invokeAll(tasks);
            Bucket expected = results.getFirst().get();
            for (var result : results) {
                assertSame(expected, result.get());
            }
        }
    }

    @Test
    void idleBucketExpiresAfterTwoHours() {
        BucketStore store = store();
        BucketKey key = new BucketKey(RateLimitPolicy.LOGIN, "subject");
        Bucket first = store.getOrCreate(key);

        clock.addAndGet(Duration.ofHours(2).plusSeconds(1).toNanos());

        assertNotSame(first, store.getOrCreate(key));
    }

    @Test
    void cacheRetainsBucketsForLongerConfiguredPolicies() {
        properties.getSignup().setPeriod(Duration.ofHours(3));
        BucketStore store = store();
        BucketKey key = new BucketKey(RateLimitPolicy.SIGNUP, "subject");
        Bucket first = store.getOrCreate(key);

        clock.addAndGet(Duration.ofHours(2).plusMinutes(30).toNanos());
        assertSame(first, store.getOrCreate(key));

        clock.addAndGet(Duration.ofHours(3).plusSeconds(1).toNanos());
        assertNotSame(first, store.getOrCreate(key));
    }

    @Test
    void bucketKeyRejectsBlankSubjectAndRedactsDiagnostics() {
        assertThrows(IllegalArgumentException.class,
                () -> new BucketKey(RateLimitPolicy.LOGIN, " "));
        BucketKey key = new BucketKey(RateLimitPolicy.LOGIN, "private-subject");
        assertFalse(key.toString().contains("private-subject"));
    }
}
