package com.infyro.ifc.repository.projectionInterface;

import com.infyro.ifc.enums.HarvestUnit;

import java.math.BigDecimal;

public interface UnitTotal {
    HarvestUnit getUnit();
    BigDecimal getTotal();
    Long getRecordCount();
}
