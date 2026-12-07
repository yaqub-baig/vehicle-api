package com.autoadda.apis.vehicle.response;

import com.autoadda.apis.vehicle.enums.ServiceRecordSource;
import com.autoadda.apis.vehicle.enums.ServiceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleServiceRecordResponse {

    private Long id;
    private Long vehicleId;
    private ServiceRecordSource source;
    private Integer externalWorkOrderId;
    // For GARAGE_WORK_ORDER records — live status fetched from garage-api; null if garage-api is unavailable.
    private String garageStatus;
    private ServiceType serviceType;
    // Set when serviceType == OTHER and the user supplied a custom label (e.g. "Wheel Alignment").
    private String customServiceType;
    private LocalDate serviceDate;
    private Integer mileageAtService;
    private String serviceDescription;
    private BigDecimal cost;
    private LocalDate nextServiceDate;
    private Integer nextServiceMileage;
    private String serviceCenterName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
