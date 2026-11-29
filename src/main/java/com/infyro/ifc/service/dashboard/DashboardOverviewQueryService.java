package com.infyro.ifc.service.dashboard;

import com.infyro.ifc.cache.CacheNames;
import com.infyro.ifc.cache.OverviewCacheKey;
import com.infyro.ifc.dto.dashboard.CropProgressResponse;
import com.infyro.ifc.dto.dashboard.ExpenseBreakDownResponse;
import com.infyro.ifc.dto.dashboard.OverviewCardsResponse;
import com.infyro.ifc.dto.dashboard.RecentActivityResponse;
import com.infyro.ifc.enums.CropPlantingStatus;
import com.infyro.ifc.mapper.DashboardOverviewMapper;
import com.infyro.ifc.repository.*;
import com.infyro.ifc.repository.projectionInterface.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Read-side dashboard queries. Caches contain response DTOs, not HTTP
 * responses, JPA entities or repository projections.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardOverviewQueryService {

    private final FarmRepo farmRepo;
    private final FieldRepo fieldRepo;
    private final CropPlantingRepo cropPlantingRepo;
    private final ExpenseRepo expenseRepo;
    private final HarvestRecordRepo harvestRecordRepo;
    private final DashboardOverviewMapper dashboardOverviewMapper;
    private final CropActivityLogRepo cropActivityLogRepo;

    @Cacheable(cacheNames = CacheNames.OVERVIEW_CARDS, key = "#p0")
    public OverviewCardsResponse overviewCards(OverviewCacheKey key) {
        String email = key.ownerEmail();
        LocalDate today = key.date();
        LocalDate startDate = today.withDayOfMonth(1);

        List<CropPlantingStatus> statuses = List.of(
                CropPlantingStatus.ACTIVE, CropPlantingStatus.HARVESTING);

        Long totalFarms = farmRepo.countTotalFarmsByOwnerEmail(email);
        Long totalFields = fieldRepo.countTotalFieldsByOwnerEmail(email);
        PlantingCountProjection plantingCounts =
                cropPlantingRepo.getPlantingCountsByOwnerEmail(email, statuses);
        ExpenseSummaryProjection expenseSummary =
                expenseRepo.getExpenseSummaryByOwnerEmail(email, startDate, today);
        HarvestSummaryProjection harvestSummary =
                harvestRecordRepo.getHarvestSummaryByOwnerEmail(email, startDate, today);

        return new OverviewCardsResponse(
                totalFarms,
                totalFields,
                plantingCounts.getTotalActivePlantings(),
                plantingCounts.getTotalPlantings(),
                expenseSummary.getTotalExpenses(),
                expenseSummary.getTotalExpensesCurrentMonth(),
                harvestSummary.getTotalHarvestRecords(),
                harvestSummary.getTotalHarvestRecordsCurrentMonth());
    }

    @Cacheable(cacheNames = CacheNames.CROP_PROGRESS, key = "#p0")
    public List<CropProgressResponse> cropProgress(OverviewCacheKey key) {
        List<CropProgressProjection> projections =
                cropPlantingRepo.findCropProgress(key.ownerEmail(), PageRequest.of(0, 5));
        return dashboardOverviewMapper.toCropProgressResponse(projections);
    }

    @Cacheable(cacheNames = CacheNames.RECENT_ACTIVITY, key = "#p0")
    public List<RecentActivityResponse> recentActivity(OverviewCacheKey key) {
        List<RecentActivityProjection> projections =
                cropActivityLogRepo.findRecentActivity(key.ownerEmail(), PageRequest.of(0, 5));
        return dashboardOverviewMapper.toRecentActivityResponse(projections);
    }

    @Cacheable(cacheNames = CacheNames.EXPENSE_BREAKDOWN, key = "#p0")
    public ExpenseBreakDownResponse expenseBreakDown(OverviewCacheKey key) {
        LocalDate today = key.date();
        List<ExpenseBreakDownProjection> totals =
                expenseRepo.findExpenseBreakDownByOwnerEmail(
                        key.ownerEmail(), today.withDayOfMonth(1), today);
        return dashboardOverviewMapper.toExpenseBreakDownResponse(totals);
    }
}
