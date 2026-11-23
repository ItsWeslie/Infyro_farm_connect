package com.infyro.ifc.repository.projectionInterface;

import java.math.BigDecimal;

public interface ExpenseSummaryProjection {
    BigDecimal getTotalExpenses();
    BigDecimal getTotalExpensesCurrentMonth();
}
