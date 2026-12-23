package com.autoadda.apis.vehicle.response;

import com.autoadda.apis.vehicle.entity.MediaFile;
import com.autoadda.apis.vehicle.enums.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatalogueOfferingResponse {

    private Long id;
    private Long companyId;
    private String companyName;
    /** The showroom's address (Company.showroomAddress); null if the company has none. */
    private String companyAddress;
    private String brand;
    private String model;
    private String trimName;
    private Integer modelYear;
    private BigDecimal indicativePrice;
    private String description;
    private List<MediaFile> images;
    private CatalogueOfferingStatus status;

    private CatalogueBodyType bodyType;
    private Integer seats;
    private Integer doors;
    private CatalogueRegionalSpec regionalSpec;
    private CatalogueOfferingCondition condition;
    private CatalogueFuelType fuelType;
    private BigDecimal engineSizeLitres;
    private Integer cylinders;
    private Integer horsepower;
    private Integer torqueNm;
    private CatalogueTransmission transmission;
    private CatalogueDrivetrain drivetrain;
    private Integer topSpeedKmh;
    private BigDecimal acceleration0To100;
    private BigDecimal fuelEconomyL100km;
    private Integer electricRangeKm;
    private BigDecimal batteryKwh;
    private List<String> exteriorColours;
    private List<String> interiorColours;
    private VehicleFeaturesResponse features;
    private CatalogueStockStatus stockStatus;
    private Integer deliveryWeeks;
    private Integer unitsAvailable;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
