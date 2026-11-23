package com.infyro.ifc.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public record ExpenseBreakDownResponse(
        BigDecimal totalExpense,
        List<CategoryExpense> expenses
){}
