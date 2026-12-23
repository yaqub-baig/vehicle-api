package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.dao.CompanyRepository;
import com.autoadda.apis.vehicle.dao.MediaFileRepository;
import com.autoadda.apis.vehicle.entity.CatalogueOffering;
import com.autoadda.apis.vehicle.entity.Company;
import com.autoadda.apis.vehicle.entity.MediaFile;
import com.autoadda.apis.vehicle.enums.*;
import com.autoadda.apis.vehicle.exception.InvalidInputException;
import com.autoadda.apis.vehicle.request.CatalogueOfferingRequest;
import com.autoadda.apis.vehicle.response.CatalogueOfferingResponse;
import com.autoadda.apis.vehicle.util.CatalogueOfferingSpecs;
import com.autoadda.apis.vehicle.util.VehicleFeatures;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class CatalogueOfferingMapper {

    private final MediaFileRepository mediaFileRepository;
    private final CompanyRepository companyRepository;

    public CatalogueOffering toEntity(CatalogueOfferingRequest request, Long companyId) {
        CatalogueOffering offering = CatalogueOffering.builder()
                .companyId(companyId)
                .brand(request.getBrand())
                .model(request.getModel())
                .trimName(request.getTrimName())
                .modelYear(request.getModelYear())
                .indicativePrice(request.getIndicativePrice())
                .description(request.getDescription())
                .images(resolveImages(request.getImageIds()))
                .status(CatalogueOfferingStatus.ACTIVE)
                .isDeleted(false)
                .build();
        applyDetails(offering, request);
        if (offering.getCondition() == null) {
            offering.setCondition(CatalogueOfferingCondition.NEW);
        }
        return offering;
    }

    public void applyUpdate(CatalogueOffering offering, CatalogueOfferingRequest request) {
        offering.setBrand(request.getBrand());
        offering.setModel(request.getModel());
        offering.setTrimName(request.getTrimName());
        offering.setModelYear(request.getModelYear());
        offering.setIndicativePrice(request.getIndicativePrice());
        offering.setDescription(request.getDescription());
        if (request.getImageIds() != null) {
            // images has orphanRemoval: replace the contents of the managed collection, never the collection itself
            List<MediaFile> images = resolveImages(request.getImageIds());
            if (offering.getImages() == null) {
                offering.setImages(new ArrayList<>());
            }
            offering.getImages().clear();
            if (images != null) {
                offering.getImages().addAll(images);
            }
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            offering.setStatus(parseStatus(request.getStatus()));
        }
        applyDetails(offering, request);
    }

    /**
     * Vehicle details: a field is changed only when it is sent, so an older client that doesn't
     * know about them never wipes them. Lists: null keeps, [] clears, a list replaces.
     * Everything is parsed/validated before anything is set, so a bad value changes nothing.
     */
    private void applyDetails(CatalogueOffering o, CatalogueOfferingRequest r) {
        CatalogueBodyType bodyType = CatalogueOfferingSpecs.parseChoice(CatalogueBodyType.class, r.getBodyType(), "body type");
        CatalogueRegionalSpec regionalSpec = CatalogueOfferingSpecs.parseChoice(CatalogueRegionalSpec.class, r.getRegionalSpec(), "regional spec");
        CatalogueOfferingCondition condition = CatalogueOfferingSpecs.parseChoice(CatalogueOfferingCondition.class, r.getCondition(), "condition");
        CatalogueFuelType fuelType = CatalogueOfferingSpecs.parseChoice(CatalogueFuelType.class, r.getFuelType(), "fuel type");
        CatalogueTransmission transmission = CatalogueOfferingSpecs.parseChoice(CatalogueTransmission.class, r.getTransmission(), "transmission");
        CatalogueDrivetrain drivetrain = CatalogueOfferingSpecs.parseChoice(CatalogueDrivetrain.class, r.getDrivetrain(), "drivetrain");
        CatalogueStockStatus stockStatus = CatalogueOfferingSpecs.parseChoice(CatalogueStockStatus.class, r.getStockStatus(), "stock status");
        List<String> exterior = r.getExteriorColours() == null ? null
                : CatalogueOfferingSpecs.cleanColours(r.getExteriorColours(), "Exterior colour");
        List<String> interior = r.getInteriorColours() == null ? null
                : CatalogueOfferingSpecs.cleanColours(r.getInteriorColours(), "Interior colour");
        Set<String> features = r.getFeatures() == null ? null
                : CatalogueOfferingSpecs.validateFeatures(r.getFeatures());

        if (bodyType != null) o.setBodyType(bodyType);
        if (r.getSeats() != null) o.setSeats(r.getSeats());
        if (r.getDoors() != null) o.setDoors(r.getDoors());
        if (regionalSpec != null) o.setRegionalSpec(regionalSpec);
        if (condition != null) o.setCondition(condition);
        if (fuelType != null) o.setFuelType(fuelType);
        if (r.getEngineSizeLitres() != null) o.setEngineSizeLitres(r.getEngineSizeLitres());
        if (r.getCylinders() != null) o.setCylinders(r.getCylinders());
        if (r.getHorsepower() != null) o.setHorsepower(r.getHorsepower());
        if (r.getTorqueNm() != null) o.setTorqueNm(r.getTorqueNm());
        if (transmission != null) o.setTransmission(transmission);
        if (drivetrain != null) o.setDrivetrain(drivetrain);
        if (r.getTopSpeedKmh() != null) o.setTopSpeedKmh(r.getTopSpeedKmh());
        if (r.getAcceleration0To100() != null) o.setAcceleration0To100(r.getAcceleration0To100());
        if (r.getFuelEconomyL100km() != null) o.setFuelEconomyL100km(r.getFuelEconomyL100km());
        if (r.getElectricRangeKm() != null) o.setElectricRangeKm(r.getElectricRangeKm());
        if (r.getBatteryKwh() != null) o.setBatteryKwh(r.getBatteryKwh());
        if (stockStatus != null) o.setStockStatus(stockStatus);
        if (r.getDeliveryWeeks() != null) o.setDeliveryWeeks(r.getDeliveryWeeks());
        if (r.getUnitsAvailable() != null) o.setUnitsAvailable(r.getUnitsAvailable());

        // Element collections: change the managed collection's contents, never swap the collection.
        if (exterior != null) {
            if (o.getExteriorColours() == null) o.setExteriorColours(new ArrayList<>());
            o.getExteriorColours().clear();
            o.getExteriorColours().addAll(exterior);
        }
        if (interior != null) {
            if (o.getInteriorColours() == null) o.setInteriorColours(new ArrayList<>());
            o.getInteriorColours().clear();
            o.getInteriorColours().addAll(interior);
        }
        if (features != null) {
            if (o.getFeatures() == null) o.setFeatures(new HashSet<>());
            o.getFeatures().clear();
            o.getFeatures().addAll(features);
        }
    }

    public CatalogueOfferingResponse toResponse(CatalogueOffering entity) {
        if (entity == null) {
            return null;
        }

        CatalogueOfferingResponse.CatalogueOfferingResponseBuilder builder = CatalogueOfferingResponse.builder()
                .id(entity.getId())
                .companyId(entity.getCompanyId())
                .brand(entity.getBrand())
                .model(entity.getModel())
                .trimName(entity.getTrimName())
                .modelYear(entity.getModelYear())
                .indicativePrice(entity.getIndicativePrice())
                .description(entity.getDescription())
                .images(entity.getImages())
                .status(entity.getStatus())
                .bodyType(entity.getBodyType())
                .seats(entity.getSeats())
                .doors(entity.getDoors())
                .regionalSpec(entity.getRegionalSpec())
                .condition(entity.getCondition())
                .fuelType(entity.getFuelType())
                .engineSizeLitres(entity.getEngineSizeLitres())
                .cylinders(entity.getCylinders())
                .horsepower(entity.getHorsepower())
                .torqueNm(entity.getTorqueNm())
                .transmission(entity.getTransmission())
                .drivetrain(entity.getDrivetrain())
                .topSpeedKmh(entity.getTopSpeedKmh())
                .acceleration0To100(entity.getAcceleration0To100())
                .fuelEconomyL100km(entity.getFuelEconomyL100km())
                .electricRangeKm(entity.getElectricRangeKm())
                .batteryKwh(entity.getBatteryKwh())
                .exteriorColours(entity.getExteriorColours() == null ? List.of() : List.copyOf(entity.getExteriorColours()))
                .interiorColours(entity.getInteriorColours() == null ? List.of() : List.copyOf(entity.getInteriorColours()))
                .features(VehicleFeatures.toResponse(entity.getFeatures()))
                .stockStatus(entity.getStockStatus())
                .deliveryWeeks(entity.getDeliveryWeeks())
                .unitsAvailable(entity.getUnitsAvailable())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt());

        if (entity.getCompanyId() != null) {
            // One lookup for both: the showroom's name and its address (Company.showroomAddress).
            companyRepository.findById(entity.getCompanyId()).ifPresent(company -> builder
                    .companyName(company.getName())
                    .companyAddress(company.getShowroomAddress()));
        }

        return builder.build();
    }

    public List<CatalogueOfferingResponse> toResponseList(List<CatalogueOffering> entities) {
        return entities.stream().map(this::toResponse).toList();
    }

    public CatalogueOfferingStatus parseStatus(String value) {
        try {
            return CatalogueOfferingStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException("Invalid catalogue offering status: " + value);
        }
    }

    private List<MediaFile> resolveImages(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) {
            return null;
        }
        return mediaFileRepository.findAllById(imageIds);
    }
}
