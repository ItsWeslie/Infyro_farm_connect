package com.infyro.ifc.dto.dashboard;

import java.math.BigDecimal;

public record OverviewCardsResponse(
        Long totalFarms,
        Long totalFields,
        Long totalActivePlantings,
        Long totalPlantings,
        BigDecimal totalExpenses,
        BigDecimal totalExpensesCurrentMonth,
        Long totalHarvestRecords,
        Long totalHarvestCurrentMonth
) {}
