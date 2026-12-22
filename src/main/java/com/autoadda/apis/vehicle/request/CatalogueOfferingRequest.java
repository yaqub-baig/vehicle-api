package com.autoadda.apis.vehicle.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatalogueOfferingRequest {

    @NotBlank(message = "Brand is required")
    private String brand;

    @NotBlank(message = "Model is required")
    private String model;

    private String trimName;

    @NotNull(message = "Model year is required")
    @Min(value = 1900, message = "Model year is not valid")
    private Integer modelYear;

    @NotNull(message = "Indicative price is required")
    @Positive(message = "Indicative price must be greater than zero")
    private BigDecimal indicativePrice;

    private String description;

    // MediaFile ids returned from POST /mediafiles/upload.
    private List<Long> imageIds;

    // Optional, update only: "ACTIVE" | "INACTIVE" | "ARCHIVED".
    private String status;

    // ---- Vehicle details, all optional. On update a field that is left out keeps its value. ----
    // Choice fields are case-insensitive strings; an unknown value is a 400 listing the allowed ones.
    private String bodyType;
    @Min(value = 1, message = "Seats must be between 1 and 60")
    @Max(value = 60, message = "Seats must be between 1 and 60")
    private Integer seats;
    @Min(value = 1, message = "Doors must be between 1 and 6")
    @Max(value = 6, message = "Doors must be between 1 and 6")
    private Integer doors;
    private String regionalSpec;
    private String condition;

    private String fuelType;
    @DecimalMin(value = "0.1", message = "Engine size must be between 0.1 and 10.0 litres")
    @DecimalMax(value = "10.0", message = "Engine size must be between 0.1 and 10.0 litres")
    private BigDecimal engineSizeLitres;
    @Min(value = 0, message = "Cylinders must be between 0 and 16")
    @Max(value = 16, message = "Cylinders must be between 0 and 16")
    private Integer cylinders;
    @Min(value = 1, message = "Horsepower must be between 1 and 2000")
    @Max(value = 2000, message = "Horsepower must be between 1 and 2000")
    private Integer horsepower;
    @Min(value = 1, message = "Torque must be between 1 and 3000 Nm")
    @Max(value = 3000, message = "Torque must be between 1 and 3000 Nm")
    private Integer torqueNm;
    private String transmission;
    private String drivetrain;
    @Min(value = 1, message = "Top speed must be between 1 and 500 km/h")
    @Max(value = 500, message = "Top speed must be between 1 and 500 km/h")
    private Integer topSpeedKmh;
    @DecimalMin(value = "1.0", message = "0-100 km/h must be between 1.0 and 30.0 seconds")
    @DecimalMax(value = "30.0", message = "0-100 km/h must be between 1.0 and 30.0 seconds")
    private BigDecimal acceleration0To100;
    @DecimalMin(value = "0.0", message = "Fuel economy must be between 0.0 and 50.0 L/100km")
    @DecimalMax(value = "50.0", message = "Fuel economy must be between 0.0 and 50.0 L/100km")
    private BigDecimal fuelEconomyL100km;
    @Min(value = 1, message = "Electric range must be between 1 and 2000 km")
    @Max(value = 2000, message = "Electric range must be between 1 and 2000 km")
    private Integer electricRangeKm;
    @DecimalMin(value = "1.0", message = "Battery must be between 1.0 and 300.0 kWh")
    @DecimalMax(value = "300.0", message = "Battery must be between 1.0 and 300.0 kWh")
    private BigDecimal batteryKwh;

    /** null = keep, [] = clear, list = replace. */
    @Size(max = 20, message = "At most 20 exterior colours")
    private List<String> exteriorColours;
    /** null = keep, [] = clear, list = replace. */
    @Size(max = 20, message = "At most 20 interior colours")
    private List<String> interiorColours;
    /** Codes from GET /vehicles/feature-options, Modified section excluded. null = keep, [] = clear. */
    private List<String> features;

    private String stockStatus;
    @Min(value = 0, message = "Delivery weeks must be between 0 and 104")
    @Max(value = 104, message = "Delivery weeks must be between 0 and 104")
    private Integer deliveryWeeks;
    @Min(value = 0, message = "Units available must be between 0 and 10000")
    @Max(value = 10000, message = "Units available must be between 0 and 10000")
    private Integer unitsAvailable;
}
