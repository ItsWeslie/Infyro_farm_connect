package com.infyro.ifc.config;

import com.infyro.ifc.cache.CacheNames;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.support.NoOpCacheManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class CacheConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(CacheConfig.class);

    @Test
    void registersOnlyKnownApplicationCachesWithIndependentPolicies() {
        contextRunner.run(context -> {
            assertNull(context.getStartupFailure());
            CacheManager manager = context.getBean(CacheManager.class);

            assertEquals(Set.of(CacheNames.OVERVIEW_CARDS, CacheNames.CROP_PROGRESS,
                    CacheNames.EXPENSE_BREAKDOWN, CacheNames.RECENT_ACTIVITY),
                    Set.copyOf(manager.getCacheNames()));
            assertNull(manager.getCache("unknown-cache"));
            assertPolicy(manager, CacheNames.OVERVIEW_CARDS, 1_000, 60);
            assertPolicy(manager, CacheNames.CROP_PROGRESS, 1_000, 60);
            assertPolicy(manager, CacheNames.EXPENSE_BREAKDOWN, 1_000, 60);
            assertPolicy(manager, CacheNames.RECENT_ACTIVITY, 1_000, 30);

            Cache cards = requiredCache(manager, CacheNames.OVERVIEW_CARDS);
            Cache progress = requiredCache(manager, CacheNames.CROP_PROGRESS);
            cards.put("owner", "cards");
            assertNull(progress.get("owner"));
            assertEquals("cards", cards.get("owner", String.class));
        });
    }

    @Test
    void bindsExternalSettingsIndependently() {
        contextRunner.withPropertyValues(
                "app.cache.overview-cards.maximum-size=50",
                "app.cache.overview-cards.ttl=15s"
        ).run(context -> {
            assertNull(context.getStartupFailure());
            CacheManager manager = context.getBean(CacheManager.class);
            assertPolicy(manager, CacheNames.OVERVIEW_CARDS, 50, 15);
            assertPolicy(manager, CacheNames.CROP_PROGRESS, 1_000, 60);
        });
    }

    @Test
    void rejectsInvalidCacheSettings() {
        for (String property : new String[]{
                "app.cache.overview-cards.maximum-size=0",
                "app.cache.recent-activity.ttl=0s",
                "app.cache.recent-activity.ttl=-1s"
        }) {
            contextRunner.withPropertyValues(property)
                    .run(context -> assertNotNull(context.getStartupFailure()));
        }
    }

    @Test
    void disablingApplicationCacheDoesNotRetainValues() {
        contextRunner.withPropertyValues("app.cache.enabled=false").run(context -> {
            assertNull(context.getStartupFailure());
            CacheManager manager = context.getBean(CacheManager.class);
            assertInstanceOf(NoOpCacheManager.class, manager);
            Cache cache = requiredCache(manager, CacheNames.OVERVIEW_CARDS);
            cache.put("owner", "value");
            assertNull(cache.get("owner"));
        });
    }

    @Test
    void ordinaryEvictionIsDeferredUntilCommit() {
        contextRunner.run(context -> {
            assertNull(context.getStartupFailure());
            Cache cache = requiredCache(context.getBean(CacheManager.class), CacheNames.OVERVIEW_CARDS);
            cache.put("owner", "old");

            TransactionSynchronizationManager.initSynchronization();
            try {
                cache.evict("owner");
                assertEquals("old", cache.get("owner", String.class));
                TransactionSynchronizationManager.getSynchronizations()
                        .forEach(TransactionSynchronization::afterCommit);
                assertNull(cache.get("owner"));
            } finally {
                TransactionSynchronizationManager.clearSynchronization();
            }
        });
    }

    @Test
    void ordinaryEvictionDoesNotRunAfterRollback() {
        contextRunner.run(context -> {
            assertNull(context.getStartupFailure());
            Cache cache = requiredCache(context.getBean(CacheManager.class), CacheNames.OVERVIEW_CARDS);
            cache.put("owner", "old");

            TransactionSynchronizationManager.initSynchronization();
            try {
                cache.evict("owner");
                TransactionSynchronizationManager.getSynchronizations().forEach(sync ->
                        sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
            } finally {
                TransactionSynchronizationManager.clearSynchronization();
            }
            assertEquals("old", cache.get("owner", String.class));
        });
    }

    private Cache requiredCache(CacheManager manager, String name) {
        return Objects.requireNonNull(manager.getCache(name));
    }

    private void assertPolicy(CacheManager manager, String name, long size, long ttlSeconds) {
        var nativeCache = (com.github.benmanes.caffeine.cache.Cache<?, ?>)
                requiredCache(manager, name).getNativeCache();
        assertEquals(size, nativeCache.policy().eviction().orElseThrow().getMaximum());
        assertEquals(ttlSeconds, nativeCache.policy().expireAfterWrite().orElseThrow()
                .getExpiresAfter(TimeUnit.SECONDS));
    }
}
