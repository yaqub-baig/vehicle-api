package com.autoadda.apis.vehicle.response;

import com.autoadda.apis.vehicle.enums.VehicleFeatureSection;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** A checklist section and its options, as served by GET /vehicles/feature-options. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleFeatureSectionResponse {
    private VehicleFeatureSection section;
    private String label;
    private List<VehicleFeatureItem> options;
}
