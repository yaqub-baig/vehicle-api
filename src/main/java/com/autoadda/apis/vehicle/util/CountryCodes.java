package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.exception.InvalidInputException;

import java.util.Locale;
import java.util.Set;

/** ISO 3166-1 alpha-2 country codes (e.g. "AE", "IN"). Same rules as identity-api's profile nationality. */
public final class CountryCodes {

    private static final Set<String> ISO_ALPHA2 = Set.of(Locale.getISOCountries());

    private CountryCodes() {
    }

    /** null/blank → null; otherwise trims and upper-cases, throwing if it is not a known ISO alpha-2 code. */
    public static String normalizeOptional(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (!ISO_ALPHA2.contains(normalized)) {
            throw new InvalidInputException("nationality must be an ISO 3166-1 alpha-2 country code, e.g. AE");
        }
        return normalized;
    }
}
