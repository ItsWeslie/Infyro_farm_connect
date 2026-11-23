package com.infyro.ifc.mapper;

import com.infyro.ifc.dto.dashboard.CategoryExpense;
import com.infyro.ifc.dto.dashboard.CropProgressResponse;
import com.infyro.ifc.dto.dashboard.ExpenseBreakDownResponse;
import com.infyro.ifc.dto.dashboard.RecentActivityResponse;
import com.infyro.ifc.repository.projectionInterface.CropProgressProjection;
import com.infyro.ifc.repository.projectionInterface.ExpenseBreakDownProjection;
import com.infyro.ifc.repository.projectionInterface.RecentActivityProjection;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DashboardOverviewMapper {
    public List<CropProgressResponse> toCropProgressResponse(List<CropProgressProjection> projectionList)
    {
        return projectionList.stream()
                .map(projection -> new CropProgressResponse(
                        projection.getCropName(),
                        projection.getFieldName(),
                        projection.getCropArea(),
                        projection.getHarvestDate(),
                        projection.getFarmName(),
                        projection.getCropPlantingStatus()
                ))
                .toList();
    }

    public List<RecentActivityResponse> toRecentActivityResponse(List<RecentActivityProjection> projectionList)
    {
        return projectionList.stream()
                .map(projection -> new RecentActivityResponse(
                        projection.getCropName(),
                        projection.getCropField(),
                        projection.getCropStage(),
                        projection.getCreatedAt()
                ))
                .toList();
    }

    public ExpenseBreakDownResponse toExpenseBreakDownResponse(List<ExpenseBreakDownProjection> projectionList)
    {
        BigDecimal totalAmount = projectionList.isEmpty()
                ? BigDecimal.ZERO
                : projectionList.getFirst().getTotalAmount();

        List<CategoryExpense> expenses = projectionList.stream()
                .map(projection -> new CategoryExpense(
                        projection.getCategory(),
                        projection.getExpense()
                )).toList();

        return new ExpenseBreakDownResponse(totalAmount, expenses);
    }
}
