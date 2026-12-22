package com.autoadda.apis.vehicle.entity;

import com.autoadda.apis.vehicle.enums.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A brand/model/trim a NEW_CAR_SHOWROOM offers. This is a catalogue entry, not a specific
 * chassis - buyers browse it and request a quote rather than buying a unit directly.
 */
@Entity
@Table(name = "catalogue_offering")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CatalogueOffering {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_id", nullable = false)
    private Long companyId;

    @Column(nullable = false)
    private String brand;

    @Column(nullable = false)
    private String model;

    // "trim" is a reserved word in some SQL dialects - use trim_name.
    @Column(name = "trim_name")
    private String trimName;

    // "year" is a MySQL keyword - use model_year.
    @Column(name = "model_year")
    private Integer modelYear;

    @Column(name = "indicative_price", precision = 12, scale = 2)
    private BigDecimal indicativePrice;

    @Column(length = 2000)
    private String description;

    @OneToMany(orphanRemoval = true, cascade = CascadeType.ALL)
    @JoinColumn(name = "catalogue_offering_images_id")
    private List<MediaFile> images;


    // ---- Vehicle details (all optional). Choice fields are VARCHAR, never MySQL ENUMs. ----

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "body_type", length = 30)
    private CatalogueBodyType bodyType;

    @Column(name = "seats")
    private Integer seats;

    @Column(name = "doors")
    private Integer doors;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "regional_spec", length = 30)
    private CatalogueRegionalSpec regionalSpec;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "condition_type", length = 30)
    private CatalogueOfferingCondition condition;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "fuel_type", length = 30)
    private CatalogueFuelType fuelType;

    @Column(name = "engine_size_litres", precision = 3, scale = 1)
    private BigDecimal engineSizeLitres;

    @Column(name = "cylinders")
    private Integer cylinders;

    @Column(name = "horsepower")
    private Integer horsepower;

    @Column(name = "torque_nm")
    private Integer torqueNm;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "transmission", length = 30)
    private CatalogueTransmission transmission;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "drivetrain", length = 30)
    private CatalogueDrivetrain drivetrain;

    @Column(name = "top_speed_kmh")
    private Integer topSpeedKmh;

    @Column(name = "acceleration_0_to_100", precision = 3, scale = 1)
    private BigDecimal acceleration0To100;

    @Column(name = "fuel_economy_l100km", precision = 4, scale = 1)
    private BigDecimal fuelEconomyL100km;

    @Column(name = "electric_range_km")
    private Integer electricRangeKm;

    @Column(name = "battery_kwh", precision = 5, scale = 1)
    private BigDecimal batteryKwh;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "catalogue_offering_exterior_colour", joinColumns = @JoinColumn(name = "offering_id"))
    @OrderColumn(name = "position")
    @Column(name = "colour", length = 50)
    @BatchSize(size = 50)
    @Builder.Default
    private List<String> exteriorColours = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "catalogue_offering_interior_colour", joinColumns = @JoinColumn(name = "offering_id"))
    @OrderColumn(name = "position")
    @Column(name = "colour", length = 50)
    @BatchSize(size = 50)
    @Builder.Default
    private List<String> interiorColours = new ArrayList<>();

    /** Checklist codes from VehicleFeatureOption (Interior / Exterior / Features only). */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "catalogue_offering_feature", joinColumns = @JoinColumn(name = "offering_id"))
    @Column(name = "feature_code", length = 50)
    @BatchSize(size = 50)
    @Builder.Default
    private Set<String> features = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "stock_status", length = 30)
    private CatalogueStockStatus stockStatus;

    @Column(name = "delivery_weeks")
    private Integer deliveryWeeks;

    @Column(name = "units_available")
    private Integer unitsAvailable;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CatalogueOfferingStatus status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "is_deleted")
    private Boolean isDeleted;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isDeleted == null) {
            isDeleted = false;
        }
        if (status == null) {
            status = CatalogueOfferingStatus.ACTIVE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
