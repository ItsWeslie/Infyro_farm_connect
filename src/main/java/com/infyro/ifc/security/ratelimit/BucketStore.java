package com.infyro.ifc.security.ratelimit;

import io.github.bucket4j.Bucket;

/**
 * Resolves the shared rate-limit state for a policy and subject.
 * Implementations must coordinate concurrent lookups for the same key.
 */
public interface BucketStore {

    Bucket getOrCreate(BucketKey key);
}
