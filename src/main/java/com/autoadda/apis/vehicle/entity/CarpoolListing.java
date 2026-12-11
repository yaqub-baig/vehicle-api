package com.autoadda.apis.vehicle.entity;

import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.enums.DriverGender;
import com.autoadda.apis.vehicle.enums.DriverGenderPreference;
import com.autoadda.apis.vehicle.enums.LanguageSpoken;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "carpool_listing")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CarpoolListing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Integer userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CarpoolListingType type;

    @Embedded
    @AssociationOverrides({
        @AssociationOverride(name = "country", joinColumns = @JoinColumn(name = "origin_country_id")),
        @AssociationOverride(name = "stateTerritory", joinColumns = @JoinColumn(name = "origin_state_territory_id")),
        @AssociationOverride(name = "territoryArea", joinColumns = @JoinColumn(name = "origin_territory_area_id")),
        @AssociationOverride(name = "street", joinColumns = @JoinColumn(name = "origin_street_id"))
    })
    @AttributeOverrides({
        @AttributeOverride(name = "googleMapsUrl", column = @Column(name = "origin_google_maps_url", length = 500)),
        @AttributeOverride(name = "landmark", column = @Column(name = "origin_landmark", length = 500))
    })
    private Address originAddress;

    @Embedded
    @AssociationOverrides({
        @AssociationOverride(name = "country", joinColumns = @JoinColumn(name = "destination_country_id")),
        @AssociationOverride(name = "stateTerritory", joinColumns = @JoinColumn(name = "destination_state_territory_id")),
        @AssociationOverride(name = "territoryArea", joinColumns = @JoinColumn(name = "destination_territory_area_id")),
        @AssociationOverride(name = "street", joinColumns = @JoinColumn(name = "destination_street_id"))
    })
    @AttributeOverrides({
        @AttributeOverride(name = "googleMapsUrl", column = @Column(name = "destination_google_maps_url", length = 500)),
        @AttributeOverride(name = "landmark", column = @Column(name = "destination_landmark", length = 500))
    })
    private Address destinationAddress;

    @Column(name = "travel_date_time", nullable = false)
    private LocalDateTime travelDateTime;

    // Optional — only set when tripDirection == ROUND_TRIP.
    @Column(name = "return_date_time")
    private LocalDateTime returnDateTime;

    // Optional, repeating listings only — last date a trip may fall on. null = repeats until cancelled.
    @Column(name = "recurrence_end_date")
    private LocalDate recurrenceEndDate;

    // OFFER -> asking price per seat. SEEKER -> max amount willing to pay per seat.
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal budget;

    @Column(name = "available_seats")
    private Integer availableSeats;

    @Column(name = "car_description", length = 500)
    private String carDescription;

    // Optional — links to an existing registered vehicle in the system (OFFER listings).
    @ManyToOne(optional = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_details_id")
    private VehicleDetails vehicleDetails;

    // Optional photos attached to this listing.
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "carpool_listing_image",
        joinColumns = @JoinColumn(name = "listing_id"),
        inverseJoinColumns = @JoinColumn(name = "media_file_id")
    )
    @Builder.Default
    private List<MediaFile> images = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "frequency", nullable = false)
    private CarpoolFrequency frequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "trip_direction", nullable = false)
    private CarpoolTripDirection tripDirection;

    @Enumerated(EnumType.STRING)
    @Column(name = "driver_gender")
    private DriverGender driverGender;

    @Enumerated(EnumType.STRING)
    @Column(name = "driver_gender_preference")
    private DriverGenderPreference driverGenderPreference;

    // ISO 3166-1 alpha-2, e.g. "AE" (same format as the identity-api profile)
    @Column(name = "nationality", length = 2)
    private String nationality;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "carpool_listing_language", joinColumns = @JoinColumn(name = "listing_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "language", nullable = false, length = 30)
    @Builder.Default
    private Set<LanguageSpoken> languagesSpoken = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CarpoolListingStatus status;

    // Set when the system paused this listing because the vehicle is lent/rented out.
    @Column(name = "paused_reason")
    private String pausedReason;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "is_deleted")
    private Boolean isDeleted;

    // false for a listing auto-created to back a direct connection request (no listing of the
    // user's own) - kept out of browse/matches/my-listings since the owner never posted it.
    @Column(name = "discoverable")
    private Boolean discoverable;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isDeleted == null) {
            isDeleted = false;
        }
        if (status == null) {
            status = CarpoolListingStatus.ACTIVE;
        }
        if (discoverable == null) {
            discoverable = true;
        }
        if (frequency == null) {
            frequency = CarpoolFrequency.ONE_TIME;
        }
        if (tripDirection == null) {
            tripDirection = CarpoolTripDirection.ONE_WAY;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
