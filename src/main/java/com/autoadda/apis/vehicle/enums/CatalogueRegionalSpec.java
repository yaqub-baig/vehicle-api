package com.autoadda.apis.vehicle.enums;

/** Market the car is built for (GCC spec matters to UAE buyers). Stored as VARCHAR, so new values need no DB change. */
public enum CatalogueRegionalSpec {
    GCC,
    US,
    EUROPEAN,
    JAPANESE,
    OTHER
}
