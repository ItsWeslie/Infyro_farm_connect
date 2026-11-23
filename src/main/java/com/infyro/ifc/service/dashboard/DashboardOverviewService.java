package com.infyro.ifc.service.dashboard;

import com.infyro.ifc.dto.dashboard.CropProgressResponse;
import com.infyro.ifc.dto.dashboard.ExpenseBreakDownResponse;
import com.infyro.ifc.dto.dashboard.OverviewCardsResponse;
import com.infyro.ifc.dto.dashboard.RecentActivityResponse;
import com.infyro.ifc.enums.CropPlantingStatus;
import com.infyro.ifc.mapper.DashboardOverviewMapper;
import com.infyro.ifc.repository.*;
import com.infyro.ifc.repository.projectionInterface.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardOverviewService {

    private final FarmRepo farmRepo;
    private final FieldRepo fieldRepo;
    private final CropPlantingRepo cropPlantingRepo;
    private final ExpenseRepo expenseRepo;
    private final HarvestRecordRepo harvestRecordRepo;
    private final DashboardOverviewMapper dashboardOverviewMapper;
    private final CropActivityLogRepo cropActivityLogRepo;


    @Transactional(readOnly = true)
    public ResponseEntity<OverviewCardsResponse> overviewCards(String email) {

        LocalDate today = LocalDate.now();
        LocalDate startDate = today.withDayOfMonth(1);

        List<CropPlantingStatus> cropPlantingStatuses = List.of(
                CropPlantingStatus.ACTIVE,
                CropPlantingStatus.HARVESTING);

        Long totalFarms = farmRepo.countTotalFarmsByOwnerEmail(email);
        Long totalFields = fieldRepo.countTotalFieldsByOwnerEmail(email);


        PlantingCountProjection plantingCountProjection = cropPlantingRepo
                .getPlantingCountsByOwnerEmail(email,cropPlantingStatuses);

        ExpenseSummaryProjection expenseSummaryProjection = expenseRepo
                .getExpenseSummaryByOwnerEmail(email,startDate,today);

        HarvestSummaryProjection harvestSummaryProjection = harvestRecordRepo
                .getHarvestSummaryByOwnerEmail(email,startDate,today);

        OverviewCardsResponse overviewCardsResponse = new OverviewCardsResponse(
                        totalFarms,
                        totalFields,
                        plantingCountProjection.getTotalActivePlantings(),
                        plantingCountProjection.getTotalPlantings(),
                        expenseSummaryProjection.getTotalExpenses(),
                        expenseSummaryProjection.getTotalExpensesCurrentMonth(),
                        harvestSummaryProjection.getTotalHarvestRecords(),
                        harvestSummaryProjection.getTotalHarvestRecordsCurrentMonth());

        return ResponseEntity.ok(overviewCardsResponse);
    }

    public ResponseEntity<List<CropProgressResponse>> cropProgress(String email) {

        List<CropProgressProjection> cropProgressProjections = cropPlantingRepo.findCropProgress(
                email,
                PageRequest.of(0, 5)
        );

        return ResponseEntity.ok(dashboardOverviewMapper.toCropProgressResponse(cropProgressProjections));
    }

    public ResponseEntity<List<RecentActivityResponse>> recentActivity(String email) {
        List<RecentActivityProjection> recentActivityProjections = cropActivityLogRepo
                .findRecentActivity(email,PageRequest.of(0, 5));

        return ResponseEntity.ok(dashboardOverviewMapper.toRecentActivityResponse(recentActivityProjections));
    }

    public ResponseEntity<ExpenseBreakDownResponse> expenseBreakDown(String email) {

        LocalDate today = LocalDate.now();
        LocalDate startDate = today.withDayOfMonth(1);

        List<ExpenseBreakDownProjection> totals =
                expenseRepo.findExpenseBreakDownByOwnerEmail(
                        email, startDate, today
                );

        return ResponseEntity.ok(dashboardOverviewMapper.toExpenseBreakDownResponse(totals));

    }
}
