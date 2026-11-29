package com.infyro.ifc.security;

import com.infyro.ifc.enums.RateLimitPolicy;
import com.infyro.ifc.security.ratelimit.BucketKey;
import com.infyro.ifc.security.ratelimit.BucketStore;
import io.github.bucket4j.Bucket;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.function.Supplier;

/**
 * Facade for request rate limits and login failure tracking.
 * Business services use policy identifiers, not Bucket4j or cache internals.
 */
@Component
@RequiredArgsConstructor
public class RateLimitService {

    private final BucketStore bucketStore;

    public void check(RateLimitPolicy policy, String subject) {
        consume(bucketStore.getOrCreate(new BucketKey(policy, subject)));
    }

    /**
     * Reserve a permit before authentication to prevent concurrent requests
     * from bypassing the failure limit. A successful login clears failures;
     * non-authentication runtime failures return their reserved permit.
     */
    public <T> T executeLogin(String subject, Supplier<T> action) {
        Bucket bucket = bucketStore.getOrCreate(
                new BucketKey(RateLimitPolicy.LOGIN, subject));

        consume(bucket);

        try {
            T response = action.get();
            bucket.reset();
            return response;
        } catch (AuthenticationException exception) {
            // Keep the reserved token for failed authentication.
            throw exception;
        } catch (RuntimeException exception) {
            bucket.addTokens(1);
            throw exception;
        }
    }

    private void consume(Bucket bucket) {
        if (!bucket.tryConsume(1)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Too many requests");
        }
    }
}
