package com.infyro.ifc.repository.projectionInterface;

import com.infyro.ifc.enums.CropPlantingStatus;

public interface StatusCount {
    CropPlantingStatus getStatus();
    Long getTotal();
}
