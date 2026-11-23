package com.infyro.ifc.repository;

import com.infyro.ifc.model.CropActivityLog;
import com.infyro.ifc.repository.projectionInterface.RecentActivityProjection;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CropActivityLogRepo extends JpaRepository<CropActivityLog, Long> {

    List<CropActivityLog>
    findAllByCropPlanting_IdAndCropPlanting_Field_Farm_Owner_EmailOrderByDayNumberAscCreatedAtAsc(
            Long plantingId, String email);

    Optional<CropActivityLog> findByIdAndCropPlanting_Field_Farm_Owner_Email(
            Long id, String email);

    boolean existsByCropPlanting_Id(Long plantingId);

    @Query("""
    SELECT
        crop.name AS cropName,
        field.fieldName AS cropField,
        activity.cropStage AS cropStage,
        activity.createdAt AS createdAt
    FROM CropActivityLog activity
    JOIN activity.cropPlanting planting
    JOIN planting.cropType crop
    JOIN planting.field field
    JOIN field.farm farm
    WHERE farm.owner.email = :email
    ORDER BY activity.createdAt DESC, activity.id DESC
""")
    List<RecentActivityProjection> findRecentActivity(
            @Param("email") String email,
            Pageable pageable
    );
}
