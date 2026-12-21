package com.autoadda.apis.vehicle.enums;

/** The checklist sections a vehicle's features are grouped into. */
public enum VehicleFeatureSection {
    INTERIOR("Interior"),
    EXTERIOR("Exterior"),
    FEATURES("Features"),
    MODIFIED("Modified");

    private final String label;

    VehicleFeatureSection(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
