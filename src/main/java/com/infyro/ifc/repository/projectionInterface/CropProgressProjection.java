package com.infyro.ifc.repository.projectionInterface;

import com.infyro.ifc.enums.CropPlantingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface CropProgressProjection {

    String getCropName();

    String getFieldName();

    BigDecimal getCropArea();

    LocalDate getHarvestDate();

    String getFarmName();

    CropPlantingStatus getCropPlantingStatus();
}