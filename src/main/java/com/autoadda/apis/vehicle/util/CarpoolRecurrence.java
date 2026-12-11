package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolFrequency;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Rolls a repeating carpool listing (DAILY / WEEKLY / MONTHLY) forward to its next trip.
 *
 * <p>Seats and accepted connections are untouched: an accepted passenger keeps their seat on every
 * occurrence (a standing booking).
 */
public final class CarpoolRecurrence {

    private CarpoolRecurrence() {
    }

    public static boolean isRecurring(CarpoolFrequency frequency) {
        return frequency != null && frequency != CarpoolFrequency.ONE_TIME;
    }

    /**
     * The first occurrence strictly after {@code now}, stepping from {@code travelDateTime} by the
     * frequency. Returns null for ONE_TIME, or when that occurrence falls after {@code endDate}.
     */
    public static LocalDateTime nextOccurrence(LocalDateTime travelDateTime, CarpoolFrequency frequency,
                                               LocalDate endDate, LocalDateTime now) {
        if (travelDateTime == null || !isRecurring(frequency)) {
            return null;
        }
        LocalDateTime next = travelDateTime;
        while (!next.isAfter(now)) {
            next = step(next, frequency);
        }
        if (endDate != null && next.toLocalDate().isAfter(endDate)) {
            return null;
        }
        return next;
    }

    /**
     * Moves the listing's travel time (and return time, by the same amount) to the next occurrence.
     *
     * @return true if the listing was rolled forward; false if it has no further occurrence
     *         (ONE_TIME, or past its recurrence end date) and should end.
     */
    public static boolean rollForward(CarpoolListing listing, LocalDateTime now) {
        LocalDateTime next = nextOccurrence(listing.getTravelDateTime(), listing.getFrequency(),
                listing.getRecurrenceEndDate(), now);
        if (next == null) {
            return false;
        }
        if (listing.getReturnDateTime() != null) {
            Duration shift = Duration.between(listing.getTravelDateTime(), next);
            listing.setReturnDateTime(listing.getReturnDateTime().plus(shift));
        }
        listing.setTravelDateTime(next);
        return true;
    }

    private static LocalDateTime step(LocalDateTime time, CarpoolFrequency frequency) {
        return switch (frequency) {
            case DAILY -> time.plusDays(1);
            case WEEKLY -> time.plusWeeks(1);
            case MONTHLY -> time.plusMonths(1);
            case ONE_TIME -> throw new IllegalArgumentException("ONE_TIME listings don't repeat");
        };
    }
}
