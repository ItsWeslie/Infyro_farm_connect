package com.infyro.ifc.repository.projectionInterface;

import com.infyro.ifc.enums.CropStage;

import java.time.Instant;

public interface RecentActivityProjection {
    String getCropName();
    String getCropField();
    CropStage getCropStage();
    Instant getCreatedAt();
}