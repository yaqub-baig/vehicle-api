package com.autoadda.apis.vehicle.response;

import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.enums.DriverGender;
import com.autoadda.apis.vehicle.enums.DriverGenderPreference;
import com.autoadda.apis.vehicle.enums.LanguageSpoken;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarpoolListingResponse {

    private Long id;
    private Integer userId;
    private String posterName;
    // Poster's carpool rating in the role this listing puts them in: DRIVER on OFFER cards,
    // PASSENGER on SEEKER cards. posterRating is null when they have no ratings yet.
    private Double posterRating;
    private Long posterRatingCount;
    private CarpoolListingType type;
    private AddressResponse originAddress;
    private AddressResponse destinationAddress;
    private LocalDateTime travelDateTime;
    // Only populated for ROUND_TRIP listings.
    private LocalDateTime returnDateTime;
    // Repeating listings: last date a trip may fall on (null = no end). travelDateTime is always the next trip.
    private LocalDate recurrenceEndDate;
    private BigDecimal budget;
    private Integer availableSeats;
    private String carDescription;
    // Populated when the poster linked an existing registered vehicle.
    private CarpoolVehicleResponse vehicleDetails;
    private List<MediaFileResponse> images;
    private CarpoolListingStatus status;
    // Why the listing is paused, e.g. the vehicle is lent out. null when not paused by the system.
    private String pausedReason;
    private CarpoolFrequency frequency;
    private CarpoolTripDirection tripDirection;
    private DriverGender driverGender;
    private DriverGenderPreference driverGenderPreference;
    // ISO 3166-1 alpha-2, e.g. "AE"
    private String nationality;
    private Set<LanguageSpoken> languagesSpoken;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
