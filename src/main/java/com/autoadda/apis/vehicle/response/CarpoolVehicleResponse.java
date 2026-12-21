package com.autoadda.apis.vehicle.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarpoolVehicleResponse {
    private Integer id;
    private String brand;
    private String model;
    private String year;
    private String vehicleColor;
    private String nickName;
    private Long mainImageId;
    private VehicleFeaturesResponse features;
    private Boolean isModified;
}
