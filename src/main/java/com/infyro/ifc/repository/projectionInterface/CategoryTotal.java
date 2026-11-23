package com.infyro.ifc.repository.projectionInterface;

import com.infyro.ifc.enums.ExpenseCategory;

import java.math.BigDecimal;

public interface CategoryTotal {
    ExpenseCategory getCategory();
    BigDecimal getTotal();
    Long getRecordCount();
}
