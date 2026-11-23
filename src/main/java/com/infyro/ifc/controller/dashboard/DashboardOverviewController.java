package com.infyro.ifc.controller.dashboard;

import com.infyro.ifc.api.APIConstants;
import com.infyro.ifc.dto.dashboard.CropProgressResponse;
import com.infyro.ifc.dto.dashboard.ExpenseBreakDownResponse;
import com.infyro.ifc.dto.dashboard.OverviewCardsResponse;
import com.infyro.ifc.dto.dashboard.RecentActivityResponse;
import com.infyro.ifc.service.dashboard.DashboardOverviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping(APIConstants.OVERVIEW)
@RequiredArgsConstructor
public class DashboardOverviewController {

    private final DashboardOverviewService dashboardOverviewService;

    @GetMapping(APIConstants.Overview.CARDS)
    public ResponseEntity<OverviewCardsResponse> overviewCards(Principal principal) {
        String userEmail = principal.getName();
        return dashboardOverviewService.overviewCards(userEmail);
    }

    @GetMapping(APIConstants.Overview.CROP_PROGRESS)
    public ResponseEntity<List<CropProgressResponse>> cropProgress(Principal principal) {
        String userEmail = principal.getName();
        return dashboardOverviewService.cropProgress(userEmail);
    }

    @GetMapping(APIConstants.Overview.RECENT_ACTIVITIES)
    public ResponseEntity<List<RecentActivityResponse>> recentActivities(Principal principal) {
        String userEmail = principal.getName();
        return dashboardOverviewService.recentActivity(userEmail);
    }

    @GetMapping(APIConstants.Overview.EXPENSE_BREAKDOWN)
    public ResponseEntity<ExpenseBreakDownResponse> expenseBreakdown(Principal principal) {
        String userEmail = principal.getName();
        return dashboardOverviewService.expenseBreakDown(userEmail);
    }
}
