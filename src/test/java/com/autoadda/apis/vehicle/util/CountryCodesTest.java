package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CountryCodesTest {

    @Test
    void blankMeansNotGiven() {
        assertNull(CountryCodes.normalizeOptional(null));
        assertNull(CountryCodes.normalizeOptional("  "));
    }

    @Test
    void normalizesCaseAndWhitespace() {
        assertEquals("AE", CountryCodes.normalizeOptional(" ae "));
    }

    @Test
    void rejectsUnknownOrMalformedCodes() {
        assertThrows(InvalidInputException.class, () -> CountryCodes.normalizeOptional("UAE"));
        assertThrows(InvalidInputException.class, () -> CountryCodes.normalizeOptional("XX"));
        assertThrows(InvalidInputException.class, () -> CountryCodes.normalizeOptional("971"));
    }
}
