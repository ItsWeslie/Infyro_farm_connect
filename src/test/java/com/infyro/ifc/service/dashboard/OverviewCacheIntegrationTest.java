package com.infyro.ifc.service.dashboard;

import com.infyro.ifc.cache.CacheNames;
import com.infyro.ifc.cache.OverviewCacheKey;
import com.infyro.ifc.dto.farm.FarmRequest;
import com.infyro.ifc.exception.FarmNotFoundException;
import com.infyro.ifc.model.User;
import com.infyro.ifc.repository.UserRepo;
import com.infyro.ifc.service.email.EmailService;
import com.infyro.ifc.service.farm.FarmService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:overview-cache-test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "app.cache.enabled=true",
        "app.cache.overview-cards.ttl=10m",
        "app.cache.crop-progress.ttl=10m",
        "app.cache.expense-breakdown.ttl=10m",
        "app.cache.recent-activity.ttl=10m"
})
@ActiveProfiles("test")
class OverviewCacheIntegrationTest {

    private static final List<String> NAMES = List.of(
            CacheNames.OVERVIEW_CARDS, CacheNames.CROP_PROGRESS,
            CacheNames.EXPENSE_BREAKDOWN, CacheNames.RECENT_ACTIVITY);

    @Autowired private DashboardOverviewService overview;
    @Autowired private DashboardOverviewQueryService queries;
    @Autowired private FarmService farms;
    @Autowired private UserRepo users;
    @Autowired private PasswordEncoder encoder;
    @Autowired private CacheManager cacheManager;
    @Autowired private PlatformTransactionManager transactionManager;
    @MockitoBean private EmailService emailService;

    @Test
    void repeatedReadsUseAllFourCachesAndIsolateOwners() {
        String first = createOwner("cache-hit-a");
        String second = createOwner("cache-hit-b");
        farms.createNewFarm(new FarmRequest("Farm A"), first);

        populate(first);
        populate(second);
        OverviewCacheKey a = OverviewCacheKey.today(first);
        OverviewCacheKey b = OverviewCacheKey.today(second);

        assertEquals(1L, Objects.requireNonNull(overview.overviewCards(first).getBody()).totalFarms());
        assertEquals(0L, Objects.requireNonNull(overview.overviewCards(second).getBody()).totalFarms());

        for (String name : NAMES) {
            Cache cache = cache(name);
            Object original = Objects.requireNonNull(cache.get(a)).get();
            assertNotNull(cache.get(b));
            var nativeCache = (com.github.benmanes.caffeine.cache.Cache<?, ?>) cache.getNativeCache();
            long hitsBefore = nativeCache.stats().hitCount();

            read(name, first);

            assertTrue(nativeCache.stats().hitCount() > hitsBefore,
                    "Expected a cache hit for " + name);
            assertSame(original, Objects.requireNonNull(cache.get(a)).get());
        }
    }

    @Test
    void committedFarmMutationEvictsOnlyAffectedOwner() {
        String first = createOwner("cache-write-a");
        String second = createOwner("cache-write-b");
        populate(first);
        populate(second);

        farms.createNewFarm(new FarmRequest("New farm"), first);

        assertAbsent(first);
        assertPresent(second);
        assertEquals(1L, Objects.requireNonNull(overview.overviewCards(first).getBody()).totalFarms());
        assertEquals(0L, Objects.requireNonNull(overview.overviewCards(second).getBody()).totalFarms());
    }

    @Test
    void failedMutationLeavesExistingEntriesUntouched() {
        String owner = createOwner("cache-failed");
        populate(owner);
        assertThrows(FarmNotFoundException.class,
                () -> farms.updateFarm(Long.MAX_VALUE, owner, new FarmRequest("Missing farm")));
        assertPresent(owner);
    }

    @Test
    void outerTransactionRollbackPreservesCachedSnapshot() {
        String owner = createOwner("cache-rollback");
        populate(owner);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            farms.createNewFarm(new FarmRequest("Rolled back farm"), owner);
            assertPresent(owner);
            status.setRollbackOnly();
        });

        assertPresent(owner);
        assertTrue(users.findUserByEmail(owner).isPresent());
        cache(CacheNames.OVERVIEW_CARDS).evict(OverviewCacheKey.today(owner));
        assertEquals(0L, Objects.requireNonNull(overview.overviewCards(owner).getBody()).totalFarms());
    }

    @Test
    void dateSensitiveQueriesUseSeparateKeysAtMonthBoundary() {
        String owner = createOwner("cache-date");
        var lastDay = new OverviewCacheKey(owner, LocalDate.of(2026, 10, 31));
        var nextDay = new OverviewCacheKey(owner, LocalDate.of(2026, 11, 1));

        queries.overviewCards(lastDay);
        queries.expenseBreakDown(lastDay);
        assertNull(cache(CacheNames.OVERVIEW_CARDS).get(nextDay));
        assertNull(cache(CacheNames.EXPENSE_BREAKDOWN).get(nextDay));

        queries.overviewCards(nextDay);
        queries.expenseBreakDown(nextDay);

        for (String name : List.of(CacheNames.OVERVIEW_CARDS, CacheNames.EXPENSE_BREAKDOWN)) {
            assertNotNull(cache(name).get(lastDay));
            assertNotNull(cache(name).get(nextDay));
        }
    }

    private String createOwner(String name) {
        String email = name + "@example.invalid";
        users.saveAndFlush(User.builder().username(name).email(email)
                .password(encoder.encode("LocalTest1!")).build());
        return email;
    }

    private void populate(String owner) {
        for (String name : NAMES) {
            read(name, owner);
        }
        assertPresent(owner);
    }

    private void read(String name, String owner) {
        switch (name) {
            case CacheNames.OVERVIEW_CARDS -> overview.overviewCards(owner);
            case CacheNames.CROP_PROGRESS -> overview.cropProgress(owner);
            case CacheNames.EXPENSE_BREAKDOWN -> overview.expenseBreakDown(owner);
            case CacheNames.RECENT_ACTIVITY -> overview.recentActivity(owner);
            default -> throw new IllegalArgumentException(name);
        }
    }

    private void assertPresent(String owner) {
        for (String name : NAMES) {
            assertNotNull(cache(name).get(OverviewCacheKey.today(owner)), name);
        }
    }

    private void assertAbsent(String owner) {
        for (String name : NAMES) {
            assertNull(cache(name).get(OverviewCacheKey.today(owner)), name);
        }
    }

    private Cache cache(String name) {
        return Objects.requireNonNull(cacheManager.getCache(name));
    }
}
