# Infyro_farm_connect

## Rate-limit policy configuration

The rate-limit migration uses `RateLimitPolicy` for stable policy identifiers and
`RateLimitProperties` for validated, externally configurable thresholds.
The defaults match the existing rate limits. No override is required.

The following optional properties can be placed in the local
`src/main/resources/application.properties` (not tracked by Git):

```properties
app.rate-limit.login.capacity=5
app.rate-limit.login.period=15m
app.rate-limit.signup.capacity=5
app.rate-limit.signup.period=60m
app.rate-limit.refresh.capacity=30
app.rate-limit.refresh.period=60m
app.rate-limit.forgot-password-ip.capacity=10
app.rate-limit.forgot-password-ip.period=60m
app.rate-limit.forgot-password-email.capacity=3
app.rate-limit.forgot-password-email.period=15m
app.rate-limit.verify-otp-ip.capacity=20
app.rate-limit.verify-otp-ip.period=15m
app.rate-limit.verify-otp-email.capacity=10
app.rate-limit.verify-otp-email.period=15m
app.rate-limit.reset-password-ip.capacity=10
app.rate-limit.reset-password-ip.period=15m
app.rate-limit.reset-password-token.capacity=5
app.rate-limit.reset-password-token.period=15m
```

For example, the environment variables `APP_RATELIMIT_LOGIN_CAPACITY` and
`APP_RATELIMIT_LOGIN_PERIOD` override the login policy (use duration values
such as `15m`). Each property is independent; omitted values retain defaults.
Capacities and periods must be positive.

These settings are registered but are not consumed by the legacy rate limiter
until the service migration is completed.

### Local rate-limit bucket storage

`BucketFactory` creates full, interval-refilled Bucket4j buckets.
`BucketStore` abstracts storage; `CaffeineBucketStore` keeps security buckets
separate from the future application cache.

Optional property (default shown):

```properties
app.rate-limit.maximum-buckets=100000
```

The environment equivalent is `APP_RATELIMIT_MAXIMUMBUCKETS`.
Idle buckets expire after the greater of two hours or the longest configured
policy period. Active buckets may still be evicted under size pressure; eviction
or process restart resets their state. This local storage is suitable for a
single backend instance, not a shared distributed security boundary.

The new store is registered but not yet used by the legacy rate limiter.
