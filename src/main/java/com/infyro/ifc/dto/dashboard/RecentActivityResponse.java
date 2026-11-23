package com.infyro.ifc.dto.dashboard;

import com.infyro.ifc.enums.CropStage;

import java.time.Instant;

public record RecentActivityResponse(
        String cropName,
        String cropField,
        CropStage cropStage,
        Instant createdAt
) {}
