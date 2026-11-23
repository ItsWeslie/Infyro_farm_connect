package com.infyro.ifc.repository.projectionInterface;

import com.infyro.ifc.enums.ExpenseCategory;

import java.math.BigDecimal;

public interface ExpenseBreakDownProjection {
    ExpenseCategory getCategory();
    BigDecimal getExpense();
    BigDecimal getTotalAmount();
}
