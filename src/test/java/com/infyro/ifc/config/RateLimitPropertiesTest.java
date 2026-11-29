package com.infyro.ifc.config;

import com.infyro.ifc.enums.RateLimitPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitPropertiesTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withUserConfiguration(RateLimitConfig.class);

    @Test
    void defaultsMatchExistingRateLimits() {
        contextRunner.run(context -> {
            assertNull(context.getStartupFailure());
            RateLimitProperties properties = context.getBean(RateLimitProperties.class);

            assertLimit(properties, RateLimitPolicy.LOGIN, 5, 15);
            assertLimit(properties, RateLimitPolicy.SIGNUP, 5, 60);
            assertLimit(properties, RateLimitPolicy.REFRESH, 30, 60);
            assertLimit(properties, RateLimitPolicy.FORGOT_PASSWORD_IP, 10, 60);
            assertLimit(properties, RateLimitPolicy.FORGOT_PASSWORD_EMAIL, 3, 15);
            assertLimit(properties, RateLimitPolicy.VERIFY_OTP_IP, 20, 15);
            assertLimit(properties, RateLimitPolicy.VERIFY_OTP_EMAIL, 10, 15);
            assertLimit(properties, RateLimitPolicy.RESET_PASSWORD_IP, 10, 15);
            assertLimit(properties, RateLimitPolicy.RESET_PASSWORD_TOKEN, 5, 15);
            assertLimit(properties, RateLimitPolicy.CONTACT_IP, 5, 60);
            assertLimit(properties, RateLimitPolicy.CONTACT_EMAIL, 3, 60);
            assertLimit(properties, RateLimitPolicy.CONTACT_GLOBAL, 20, 60);
        });
    }

    @Test
    void externalOverridesDoNotChangeOtherPoliciesOrDefaults() {
        contextRunner.withPropertyValues(
                "app.rate-limit.login.capacity=8",
                "app.rate-limit.forgot-password-email.period=20m"
        ).run(context -> {
            assertNull(context.getStartupFailure());
            RateLimitProperties properties = context.getBean(RateLimitProperties.class);

            assertLimit(properties, RateLimitPolicy.LOGIN, 8, 15);
            assertLimit(properties, RateLimitPolicy.FORGOT_PASSWORD_EMAIL, 3, 20);
            assertLimit(properties, RateLimitPolicy.SIGNUP, 5, 60);
        });
    }

    @Test
    void zeroCapacityIsRejected() {
        contextRunner.withPropertyValues("app.rate-limit.login.capacity=0")
                .run(context -> assertNotNull(context.getStartupFailure()));
    }

    @Test
    void zeroOrNegativePeriodIsRejected() {
        for (String period : new String[]{"0s", "-1s"}) {
            contextRunner.withPropertyValues("app.rate-limit.login.period=" + period)
                    .run(context -> assertNotNull(context.getStartupFailure()));
        }
    }

    private void assertLimit(
            RateLimitProperties properties,
            RateLimitPolicy policy,
            int capacity,
            long minutes
    ) {
        RateLimitProperties.Limit limit = properties.getPolicy(policy);
        assertEquals(capacity, limit.getCapacity());
        assertEquals(Duration.ofMinutes(minutes), limit.getPeriod());
    }
}
