package com.infyro.ifc.dto.dashboard;

import com.infyro.ifc.enums.ExpenseCategory;

import java.math.BigDecimal;

public record CategoryExpense(
        ExpenseCategory category,
        BigDecimal expense
) {}
