package com.autoadda.apis.vehicle.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum ServiceType {
    OIL_CHANGE,
    TYRE_ROTATION,
    BRAKE_SERVICE,
    ENGINE_SERVICE,
    GENERAL_INSPECTION,
    AC_SERVICE,
    BATTERY_REPLACEMENT,
    FILTER_REPLACEMENT,
    TRANSMISSION_SERVICE,
    FLUID_TOP_UP,
    BODY_REPAIR,
    ELECTRICAL,
    OTHER;

    @JsonCreator
    public static ServiceType fromString(String value) {
        if (value == null) return OTHER;
        try {
            return valueOf(value.trim().toUpperCase().replace(" ", "_").replace("-", "_"));
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
