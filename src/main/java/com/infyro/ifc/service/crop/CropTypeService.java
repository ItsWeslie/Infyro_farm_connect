package com.infyro.ifc.service.crop;

import com.infyro.ifc.cache.EvictOverviewCaches;

import com.infyro.ifc.dto.api.ApiResponse;
import com.infyro.ifc.dto.crop.CropTypeRequest;
import com.infyro.ifc.dto.crop.CropTypeResponse;
import com.infyro.ifc.mapper.CropTypeMapper;
import com.infyro.ifc.model.CropType;
import com.infyro.ifc.model.Farm;
import com.infyro.ifc.repository.CropPlantingRepo;
import com.infyro.ifc.repository.CropTypeRepo;
import com.infyro.ifc.repository.FarmRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CropTypeService {

    private final CropTypeRepo cropTypeRepo;
    private final CropPlantingRepo cropPlantingRepository;
    private final FarmRepo farmRepo;
    private final CropTypeMapper cropTypeMapper;

    @EvictOverviewCaches(key = "T(com.infyro.ifc.cache.OverviewCacheKey).today(#p1)")
    @Transactional
    public ResponseEntity<CropTypeResponse> create(Long farmId,
                                                   String email,
                                                   CropTypeRequest request) {

        Farm farm = getFarm(farmId, email);
        ensureUniqueName(farmId, request.name(), null);

        CropType cropType = CropType.builder()
                .name(request.name().trim())
                .description(request.description())
                .defaultMaturityTimeInDays(request.defaultMaturityTimeInDays())
                .farm(farm)
                .build();

        log.info("CropTypeService-create crop created \n Data={}",cropType.toString());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(cropTypeMapper.toResponse(cropTypeRepo.save(cropType)));
    }

    @Transactional(readOnly = true)
    public ResponseEntity<List<CropTypeResponse>> getAll(Long farmId, String email) {

        getFarm(farmId, email);

        List<CropTypeResponse> result = cropTypeRepo
                        .findAllByFarm_IdAndFarm_Owner_Email(farmId, email)
                        .stream()
                        .map(cropTypeMapper::toResponse)
                        .toList();

        log.info("CropTypeService-getAll Executed and data retrieved \n Data={}",result);
        return ResponseEntity.ok(result);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<CropTypeResponse> getById(Long farmId, Long id, String email) {
        log.info("CropTypeService-getById Data retrieved for farmID={} ",farmId);
        return ResponseEntity.ok(
                cropTypeMapper.toResponse(getCropType(farmId, id, email)));
    }

    @EvictOverviewCaches(key = "T(com.infyro.ifc.cache.OverviewCacheKey).today(#p2)")
    @Transactional
    public ResponseEntity<CropTypeResponse> update(Long farmId,
                                                   Long id,
                                                   String email,
                                                   CropTypeRequest request) {

        CropType cropType = getCropType(farmId, id, email);
        ensureUniqueName(farmId, request.name(), id);

        cropType.setName(request.name().trim());
        cropType.setDescription(request.description());
        cropType.setDefaultMaturityTimeInDays(request.defaultMaturityTimeInDays());

        log.info("CropTypeService-update Data updated \n Updated-data = {}", cropType);
        return ResponseEntity.ok(cropTypeMapper
                .toResponse(cropTypeRepo.save(cropType)));
    }

    @EvictOverviewCaches(key = "T(com.infyro.ifc.cache.OverviewCacheKey).today(#p2)")
    @Transactional
    public ResponseEntity<ApiResponse> delete(Long farmId, Long id, String email) {

        CropType cropType = getCropType(farmId, id, email);

        if (cropPlantingRepository.existsByCropType_Id(id)) {
            log.error("CropTypeService-delete Failed Crop type is used by existing plantings \n CropID={}",id);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Crop type is used by existing plantings");
        }

        cropTypeRepo.delete(cropType);

        log.info("CropTypeService-delete Executed CropType removed! \n removed_Data={}",cropType);
        return ResponseEntity.ok(new ApiResponse("Crop type deleted successfully"));
    }

    private Farm getFarm(Long farmId, String email) {
        return farmRepo.findByIdAndOwner_Email(farmId, email)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Farm not found"));
    }

    private CropType getCropType(Long farmId, Long id, String email) {

        return cropTypeRepo.findByIdAndFarm_IdAndFarm_Owner_Email(id, farmId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Crop type not found"));
    }

    private void ensureUniqueName(Long farmId, String name, Long excludedId) {

        boolean exists = excludedId == null
                ? cropTypeRepo.existsByFarm_IdAndNameIgnoreCase(farmId, name.trim())
                : cropTypeRepo
                    .existsByFarm_IdAndNameIgnoreCaseAndIdNot(farmId, name.trim(), excludedId);

        if (exists) {
            log.error("CropTypeService-ensureUniqueName " +
                    "Failed Crop type name already exists in this farm \n FarmName={} ",name);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Crop type name already exists in this farm");
        }
    }


}
