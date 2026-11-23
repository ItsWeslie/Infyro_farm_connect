package com.infyro.ifc.dto.dashboard;

import com.infyro.ifc.enums.CropPlantingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CropProgressResponse(
  String cropName,
  String fieldName,
  BigDecimal cropArea,
  LocalDate expectedHarvestDate,
  String farmName,
  CropPlantingStatus cropPlantingStatus
) {}
