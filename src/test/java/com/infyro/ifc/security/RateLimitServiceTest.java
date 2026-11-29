package com.infyro.ifc.security;

import com.infyro.ifc.config.RateLimitProperties;
import com.infyro.ifc.enums.RateLimitPolicy;
import com.infyro.ifc.security.ratelimit.BucketFactory;
import com.infyro.ifc.security.ratelimit.CaffeineBucketStore;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitServiceTest {

    private final RateLimitProperties properties = new RateLimitProperties();

    private RateLimitService limiter() {
        return new RateLimitService(
                new CaffeineBucketStore(new BucketFactory(properties), properties));
    }

    @Test
    void eachRequestPolicyAllowsExactlyItsConfiguredCapacity() {
        RateLimitService limiter = limiter();
        for (RateLimitPolicy policy : RateLimitPolicy.values()) {
            if (policy == RateLimitPolicy.LOGIN) {
                continue;
            }
            for (int i = 0; i < properties.getPolicy(policy).getCapacity(); i++) {
                limiter.check(policy, "subject");
            }
            assertTooManyRequests(() -> limiter.check(policy, "subject"));
        }
    }

    @Test
    void externallyConfiguredCapacityIsApplied() {
        properties.getSignup().setCapacity(2);
        RateLimitService limiter = limiter();
        limiter.check(RateLimitPolicy.SIGNUP, "subject");
        limiter.check(RateLimitPolicy.SIGNUP, "subject");
        assertTooManyRequests(() -> limiter.check(RateLimitPolicy.SIGNUP, "subject"));
    }

    @Test
    void failedLoginLimitBlocksAfterFiveFailures() {
        RateLimitService limiter = limiter();
        failLogin(limiter, 5);
        assertTooManyRequests(() -> limiter.executeLogin("subject",
                () -> fail("Blocked authentication must not execute")));
    }

    @Test
    void successfulLoginClearsFailedAttempts() {
        RateLimitService limiter = limiter();
        failLogin(limiter, 4);
        assertEquals("success", limiter.executeLogin("subject", () -> "success"));
        failLogin(limiter, 5);
        assertTooManyRequests(() -> limiter.executeLogin("subject", () -> "success"));
    }

    @Test
    void nonAuthenticationFailuresReturnReservedPermit() {
        RateLimitService limiter = limiter();
        for (int i = 0; i < 10; i++) {
            assertThrows(IllegalStateException.class,
                    () -> limiter.executeLogin("subject", () -> {
                        throw new IllegalStateException("internal error");
                    }));
        }
        failLogin(limiter, 5);
        assertTooManyRequests(() -> limiter.executeLogin("subject", () -> "success"));
    }

    @Test
    void policiesAndSubjectsAreIndependent() {
        RateLimitService limiter = limiter();
        failLogin(limiter, 5);
        assertDoesNotThrow(() -> limiter.executeLogin("other", () -> "success"));
        assertDoesNotThrow(() -> limiter.check(RateLimitPolicy.SIGNUP, "subject"));
    }

    @Test
    void concurrentFailedLoginAttemptsCannotExceedCapacity() throws Exception {
        RateLimitService limiter = limiter();
        AtomicInteger attempts = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(8)) {
            var tasks = new ArrayList<Callable<Integer>>();
            for (int i = 0; i < 32; i++) {
                tasks.add(() -> {
                    try {
                        return limiter.executeLogin("subject", () -> {
                            attempts.incrementAndGet();
                            throw new BadCredentialsException("invalid credentials");
                        });
                    } catch (BadCredentialsException exception) {
                        return 401;
                    } catch (ResponseStatusException exception) {
                        return exception.getStatusCode().value();
                    }
                });
            }
            int blocked = 0;
            for (var result : executor.invokeAll(tasks)) {
                int status = result.get();
                assertTrue(status == 401 || status == 429);
                if (status == 429) {
                    blocked++;
                }
            }
            assertEquals(5, attempts.get());
            assertEquals(27, blocked);
        }
    }

    private void failLogin(RateLimitService limiter, int count) {
        for (int i = 0; i < count; i++) {
            assertThrows(BadCredentialsException.class,
                    () -> limiter.executeLogin("subject", () -> {
                        throw new BadCredentialsException("invalid credentials");
                    }));
        }
    }

    private void assertTooManyRequests(Runnable action) {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, action::run);
        assertEquals(429, exception.getStatusCode().value());
        assertEquals("Too many requests", exception.getReason());
    }
}
