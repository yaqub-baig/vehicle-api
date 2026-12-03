package com.autoadda.apis.vehicle.request;

import com.autoadda.apis.vehicle.enums.ServiceType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleServiceRecordRequest {

    @NotNull(message = "Vehicle ID is required")
    private Long vehicleId;

    private ServiceType serviceType;

    private LocalDate serviceDate;

    private Integer mileageAtService;

    private String serviceDescription;

    private BigDecimal cost;

    private LocalDate nextServiceDate;

    private Integer nextServiceMileage;

    private String serviceCenterName;
}
