package com.infyro.ifc.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.infyro.ifc.cache.CacheNames;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.NoOpCacheManager;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableCaching
@EnableConfigurationProperties(CacheProperties.class)
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(CacheProperties properties) {
        if (!properties.isEnabled()) {
            return new NoOpCacheManager();
        }

        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                createCache(CacheNames.OVERVIEW_CARDS, properties.getOverviewCards()),
                createCache(CacheNames.CROP_PROGRESS, properties.getCropProgress()),
                createCache(CacheNames.EXPENSE_BREAKDOWN, properties.getExpenseBreakdown()),
                createCache(CacheNames.RECENT_ACTIVITY, properties.getRecentActivity())
        ));
        manager.initializeCaches();

        // Defer ordinary puts and evictions until a successful transaction commit.
        return new TransactionAwareCacheManagerProxy(manager);
    }

    private CaffeineCache createCache(String name, CacheProperties.Settings settings) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .maximumSize(settings.getMaximumSize())
                .expireAfterWrite(settings.getTtl())
                .recordStats()
                .build(), false);
    }
}
