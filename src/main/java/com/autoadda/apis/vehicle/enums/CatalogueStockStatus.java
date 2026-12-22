package com.autoadda.apis.vehicle.enums;

/** Whether the showroom has the car now, soon, or only to order. Stored as VARCHAR, so new values need no DB change. */
public enum CatalogueStockStatus {
    IN_STOCK,
    ARRIVING_SOON,
    ON_ORDER
}
