package com.autoadda.apis.vehicle.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** A vehicle's ticked options, grouped by section. Every list is present, empty when nothing is ticked. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleFeaturesResponse {
    private List<VehicleFeatureItem> interior = new ArrayList<>();
    private List<VehicleFeatureItem> exterior = new ArrayList<>();
    private List<VehicleFeatureItem> features = new ArrayList<>();
    private List<VehicleFeatureItem> modified = new ArrayList<>();
}
