package com.autoadda.apis.vehicle.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One checklist option: its code, display label and, for single-choice options, its group. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleFeatureItem {
    private String code;
    private String label;
    private String group;
}
