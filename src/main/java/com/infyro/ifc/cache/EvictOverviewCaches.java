package com.infyro.ifc.cache;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Evicts all four overview snapshots for a single owner after a successful
 * mutation. The transaction-aware cache manager defers eviction until commit
 * when a transaction is active.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@CacheEvict(cacheNames = {
        CacheNames.OVERVIEW_CARDS,
        CacheNames.CROP_PROGRESS,
        CacheNames.EXPENSE_BREAKDOWN,
        CacheNames.RECENT_ACTIVITY
})
public @interface EvictOverviewCaches {

    @AliasFor(annotation = CacheEvict.class, attribute = "key")
    String key() default "";
}
