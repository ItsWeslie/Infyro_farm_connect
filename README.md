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

All authentication endpoints now consume these policies through the Bucket4j-backed
`RateLimitService`.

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

The rate limiter uses interval refill anchored to bucket creation rather than
restarting the old fixed window at the first request after expiration. Login
reserves a permit before authentication, retains it for authentication failures,
and resets the bucket after success. Other runtime failures refund the permit.
Concurrent successful logins may clear state shared with in-flight attempts.
All existing thresholds and HTTP 429 error responses are preserved.


## Application caching

Spring Cache uses four explicitly registered, bounded Caffeine caches for the
dashboard overview. This cache manager is independent of the Bucket4j security
bucket store. The dashboard read-side caches and write-side invalidation are now integrated.

Optional configuration (defaults shown):

```properties
app.cache.enabled=true
app.cache.overview-cards.maximum-size=1000
app.cache.overview-cards.ttl=60s
app.cache.crop-progress.maximum-size=1000
app.cache.crop-progress.ttl=60s
app.cache.expense-breakdown.maximum-size=1000
app.cache.expense-breakdown.ttl=60s
app.cache.recent-activity.maximum-size=1000
app.cache.recent-activity.ttl=30s
```

Set `APP_CACHE_ENABLED=false` to disable application caching without disabling
rate limiting. Each cache expires entries after writing, rejects null values
and records local cache statistics. The entry limits are not byte-based limits.

Ordinary cache puts, evictions and clears are deferred to successful transaction
commit through Spring's transaction-aware cache manager. Immediate operations
(including atomic loading via get(key, Callable)) are not deferred. The dashboard
integration must use authenticated owner-scoped keys, account for date-sensitive
queries, and explicitly invalidate affected entries after database writes.
Do not cache authentication credentials, OTPs or session state.


### Dashboard cache integration

`DashboardOverviewService` delegates to `DashboardOverviewQueryService`, which
caches DTOs using `OverviewCacheKey` (authenticated owner's exact email and
server-local date). Date-sensitive aggregations use the same date as the key.
The date changes the key at midnight; old keys expire normally.

Successful mutations in FarmService, FieldService, CropTypeService,
CropPlantingService, CropActivityLogService, ExpenseService and
HarvestRecordService conservatively evict all four overview entries for the
affected owner using `@EvictOverviewCaches`. Read-only methods do not evict.
Ordinary eviction is transaction-aware. No global cache clears are used.

This is local cache-aside, not strict database/cache atomic consistency.
A concurrent cache miss may repopulate a stale snapshot after invalidation,
and a write crossing midnight may target the previous date if eviction was
scheduled before commit. The short TTL bounds normal stale entries. External
database writes or future write paths require explicit invalidation or rely on TTL.


## Contact Us (in progress)

The public endpoint is `POST /ifc/v1/contact`. Its request contains
`name` (1–100 characters), `email` (valid address, up to 254 characters),
`subject` (one of the existing landing-page labels) and `message`
(1–2000 characters). Blank values are rejected. Subject labels are General
enquiry, Product support, Feedback or suggestion, Partnership or collaboration,
and Other.

Initial configurable limits:

```properties
app.rate-limit.contact-ip.capacity=5
app.rate-limit.contact-ip.period=1h
app.rate-limit.contact-email.capacity=3
app.rate-limit.contact-email.period=1h
app.rate-limit.contact-global.capacity=20
app.rate-limit.contact-global.period=1h
```

Apply the IP, normalized email and shared global policies before processing
a valid submission or sending mail. The global limit provides an additional
bound on contact traffic, not a guarantee of email-provider quota compliance.
The existing in-memory rate-limiter limitations also apply.

The contact controller, service, templates and security permission are
implemented on the feature branch. The public POST accepts JSON and returns
the existing ApiResponse/ApiErrorResponse format. No authentication or cookies
are required. All other security rules remain unchanged; browser preflight uses
the existing CORS policy.

Example request:

```json
{
  "name": "Alex",
  "email": "alex@example.com",
  "subject": "Product support",
  "message": "I need assistance with crop management."
}
```

A successful team email send returns HTTP 200 and a message (even if the
acknowledgement fails). Invalid input returns HTTP 400, rate-limited requests
return HTTP 429, and team email delivery failures return HTTP 503.
The success response has Cache-Control: no-store.

IP rate limiting uses the servlet remote address, like the existing auth
endpoints. Verify trusted reverse-proxy forwarding configuration before
deployment; arbitrary client-supplied forwarding headers are not trusted by
the controller. DTO validation runs before the service's rate-limit checks.
CORS is not an anti-bot mechanism; the public endpoint remains callable by
non-browser clients. Frontend integration and test execution are pending.

### Contact email workflow

The contact form is email-only; no enquiry table is introduced. The team
recipient defaults to the current landing-page address:

```properties
app.contact.team-email=info@infyroinc.com
```

Override with `APP_CONTACT_TEAMEMAIL` when necessary. The existing email
provider is used for both messages. The service checks all three rate limits
before attempting delivery, sends the team notification first, and sends a
fixed-content acknowledgement only if the first send returns successfully.

The team message uses the visitor email as Reply-To. The acknowledgement uses
the team mailbox as Reply-To and contains no visitor-controlled name, subject
or message content. Both have HTML and plain-text variants. User-supplied
content in the team HTML is escaped.

The two sends are synchronous for now. A team send failure propagates through
the existing email error handler; an acknowledgement failure is logged without
personal data and does not turn an accepted enquiry into a failed submission.
SMTP acceptance does not guarantee inbox delivery. With no database or durable
queue, acknowledgement retries and guaranteed delivery are not provided.
Rate limits reduce abuse but do not prove the submitted email belongs to the
visitor. Configure SMTP connection/read/write timeouts and consider a bot
challenge if abuse occurs.


## Local verification checklist

The contact feature branch includes the rate-limit and application-cache branches.
Use Java 21 and the Maven wrapper from the repository root. On Windows PowerShell:

```powershell
.\mvnw.cmd clean test "-Dtest=RateLimitPropertiesTest,RateLimitServiceTest,BucketFactoryTest,CaffeineBucketStoreTest,RateLimitIntegrationTest"
.\mvnw.cmd test "-Dtest=CacheConfigTest,OverviewCacheIntegrationTest"
.\mvnw.cmd test "-Dtest=ContactRequestTest,ContactServiceTest,ContactIntegrationTest,ContactGlobalLimitIntegrationTest"
```

On macOS/Linux use `./mvnw` in place of `.\mvnw.cmd`.
The integration tests activate the test profile, use isolated H2 databases and
mock email delivery. They do not require live Gmail credentials or MySQL.
Run with no production environment overrides. Full regression suite:

```powershell
.\mvnw.cmd clean test
```

Inspect `target/surefire-reports` for failures. The previous full regression
run failed in other test classes; targeted tests do not replace that gate.

### Manual contact and email smoke test

Start the backend with your local development database and mail settings, not
the automated test profile. Set `APP_CONTACT_TEAMEMAIL` to a mailbox you control,
and use a second address you control for the visitor. This will send real mail.
Use the frontend branch `feature/contact-us-frontend`, set
`VITE_API_BASE_URL=http://localhost:8080`, and start Vite with `npm run dev`.
The backend allowed origin must match the Vite origin (normally
`http://localhost:5173`).

Send one valid enquiry and verify:
- HTTP 200, loading state, success toast, and cleared form.
- Team message arrives with the submitted fields and visitor Reply-To.
- Acknowledgement arrives with fixed text and team Reply-To.
- Both templates render with the configured logo and readable fallback text.
- Invalid fields prevent submission and a failed request keeps the form intact.
- The contact request carries no Authorization header or session cookies.

For manual rate-limit testing, use a controlled local mailbox and temporarily
lower the contact limit to avoid sending unnecessary email. The mock-based
tests already exercise IP, email and global limits without real delivery.
Restore the defaults after testing.

For dashboard caching, sign in to a local test account, load the overview,
create a farm, then load it again and verify the farm count updates. Repeat
with a second account to check owner isolation. Automated cache tests inspect
native Caffeine hit statistics, commit/rollback behaviour and date-scoped keys.
