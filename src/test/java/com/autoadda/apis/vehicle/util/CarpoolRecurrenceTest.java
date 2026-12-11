package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CarpoolRecurrenceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 12, 9, 0);
    private static final LocalDateTime TODAY_8AM = LocalDateTime.of(2026, 12, 12, 8, 0);

    private static CarpoolListing listing(CarpoolFrequency f, LocalDateTime travel) {
        return CarpoolListing.builder().frequency(f).travelDateTime(travel).build();
    }

    @Test
    void dailyMovesToTomorrowSameTime() {
        CarpoolListing l = listing(CarpoolFrequency.DAILY, TODAY_8AM);
        assertTrue(CarpoolRecurrence.rollForward(l, NOW));
        assertEquals(LocalDateTime.of(2026, 12, 13, 8, 0), l.getTravelDateTime());
    }

    @Test
    void dailySkipsMissedDaysToFirstFutureTrip() {
        CarpoolListing l = listing(CarpoolFrequency.DAILY, TODAY_8AM.minusDays(5));
        assertTrue(CarpoolRecurrence.rollForward(l, NOW));
        assertEquals(LocalDateTime.of(2026, 12, 13, 8, 0), l.getTravelDateTime());
    }

    @Test
    void weeklyAndMonthlyStepByTheirPeriod() {
        CarpoolListing weekly = listing(CarpoolFrequency.WEEKLY, TODAY_8AM);
        CarpoolRecurrence.rollForward(weekly, NOW);
        assertEquals(LocalDateTime.of(2026, 12, 19, 8, 0), weekly.getTravelDateTime());

        CarpoolListing monthly = listing(CarpoolFrequency.MONTHLY, TODAY_8AM);
        CarpoolRecurrence.rollForward(monthly, NOW);
        assertEquals(LocalDateTime.of(2027, 1, 12, 8, 0), monthly.getTravelDateTime());
    }

    @Test
    void returnTimeShiftsByTheSameAmount() {
        CarpoolListing l = listing(CarpoolFrequency.DAILY, TODAY_8AM);
        l.setReturnDateTime(LocalDateTime.of(2026, 12, 12, 18, 30));
        CarpoolRecurrence.rollForward(l, NOW);
        assertEquals(LocalDateTime.of(2026, 12, 13, 18, 30), l.getReturnDateTime());
    }

    @Test
    void oneTimeDoesNotRoll() {
        CarpoolListing l = listing(CarpoolFrequency.ONE_TIME, TODAY_8AM);
        assertFalse(CarpoolRecurrence.rollForward(l, NOW));
        assertEquals(TODAY_8AM, l.getTravelDateTime());
    }

    @Test
    void stopsAfterEndDate() {
        CarpoolListing l = listing(CarpoolFrequency.DAILY, TODAY_8AM);
        l.setRecurrenceEndDate(LocalDate.of(2026, 12, 12));
        assertFalse(CarpoolRecurrence.rollForward(l, NOW));
        assertEquals(TODAY_8AM, l.getTravelDateTime());
    }

    @Test
    void endDateIsInclusive() {
        CarpoolListing l = listing(CarpoolFrequency.DAILY, TODAY_8AM);
        l.setRecurrenceEndDate(LocalDate.of(2026, 12, 13));
        assertTrue(CarpoolRecurrence.rollForward(l, NOW));
        assertEquals(LocalDateTime.of(2026, 12, 13, 8, 0), l.getTravelDateTime());
    }
}
