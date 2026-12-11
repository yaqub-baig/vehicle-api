package com.autoadda.apis.vehicle.request;

import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.enums.DriverGender;
import com.autoadda.apis.vehicle.enums.DriverGenderPreference;
import com.autoadda.apis.vehicle.enums.LanguageSpoken;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarpoolListingRequest {

    @NotNull(message = "Listing type is required")
    private CarpoolListingType type;

    @NotNull(message = "Origin address is required")
    @Valid
    private AddressRequest originAddress;

    @NotNull(message = "Destination address is required")
    @Valid
    private AddressRequest destinationAddress;

    @NotNull(message = "Travel date/time is required")
    private LocalDateTime travelDateTime;

    // Optional — only relevant when tripDirection == ROUND_TRIP.
    private LocalDateTime returnDateTime;

    // Optional, DAILY/WEEKLY/MONTHLY only — last date a trip may fall on. null = repeats until cancelled.
    private LocalDate recurrenceEndDate;

    @NotNull(message = "Budget is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Budget must be greater than zero")
    private BigDecimal budget;

    // Required only when type == OFFER, validated in the service layer.
    private Integer availableSeats;

    // Optional, OFFER-only freeform description. Not linked to an existing VehicleDetails record.
    private String carDescription;

    // Optional — links to an existing registered vehicle (OFFER listings).
    private Integer vehicleDetailsId;

    // Optional — IDs of MediaFile records to attach as listing photos.
    private List<Long> imageIds;

    // Optional — defaults to ONE_TIME in the service layer.
    private CarpoolFrequency frequency;

    // Optional — defaults to ONE_WAY in the service layer.
    private CarpoolTripDirection tripDirection;

    // Optional, OFFER only — driver self-declares gender for seeker comfort.
    private DriverGender driverGender;

    // Optional, SEEKER only — preferred driver gender.
    private DriverGenderPreference driverGenderPreference;

    // Optional — poster's nationality, ISO 3166-1 alpha-2 (e.g. "AE"), as stored on the identity profile.
    private String nationality;

    // Optional — languages the poster speaks (empty = unspecified).
    private Set<LanguageSpoken> languagesSpoken;
}
