package com.autoadda.apis.vehicle.response;

import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.enums.DriverGender;
import com.autoadda.apis.vehicle.enums.DriverGenderPreference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarpoolListingResponse {

    private Long id;
    private Integer userId;
    private String posterName;
    private CarpoolListingType type;
    private AddressResponse originAddress;
    private AddressResponse destinationAddress;
    private LocalDateTime travelDateTime;
    private BigDecimal budget;
    private Integer availableSeats;
    private String carDescription;
    private CarpoolListingStatus status;
    private CarpoolFrequency frequency;
    private CarpoolTripDirection tripDirection;
    private DriverGender driverGender;
    private DriverGenderPreference driverGenderPreference;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
