package com.autoadda.apis.vehicle.enums;

/** Fuel / powertrain of a catalogue offering. Stored as VARCHAR, so new values need no DB change. */
public enum CatalogueFuelType {
    PETROL,
    DIESEL,
    HYBRID,
    PLUG_IN_HYBRID,
    ELECTRIC
}
