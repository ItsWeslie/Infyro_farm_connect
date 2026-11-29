package com.infyro.ifc.service.dashboard;

import com.infyro.ifc.cache.OverviewCacheKey;
import com.infyro.ifc.dto.dashboard.CropProgressResponse;
import com.infyro.ifc.dto.dashboard.ExpenseBreakDownResponse;
import com.infyro.ifc.dto.dashboard.OverviewCardsResponse;
import com.infyro.ifc.dto.dashboard.RecentActivityResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Preserves the existing API service contract. Cacheable DTO queries are
 * delegated to a separate Spring bean so cache interception is not bypassed
 * by self-invocation.
 */
@Service
@RequiredArgsConstructor
public class DashboardOverviewService {

    private final DashboardOverviewQueryService queries;

    public ResponseEntity<OverviewCardsResponse> overviewCards(String email) {
        return ResponseEntity.ok(queries.overviewCards(OverviewCacheKey.today(email)));
    }

    public ResponseEntity<List<CropProgressResponse>> cropProgress(String email) {
        return ResponseEntity.ok(queries.cropProgress(OverviewCacheKey.today(email)));
    }

    public ResponseEntity<List<RecentActivityResponse>> recentActivity(String email) {
        return ResponseEntity.ok(queries.recentActivity(OverviewCacheKey.today(email)));
    }

    public ResponseEntity<ExpenseBreakDownResponse> expenseBreakDown(String email) {
        return ResponseEntity.ok(queries.expenseBreakDown(OverviewCacheKey.today(email)));
    }
}
