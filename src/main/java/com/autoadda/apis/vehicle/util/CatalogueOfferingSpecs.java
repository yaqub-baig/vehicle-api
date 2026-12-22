package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.enums.VehicleFeatureOption;
import com.autoadda.apis.vehicle.enums.VehicleFeatureSection;
import com.autoadda.apis.vehicle.exception.InvalidInputException;

import java.util.*;
import java.util.stream.Collectors;

/** Parsing and validation for the vehicle details of a showroom catalogue offering. */
public final class CatalogueOfferingSpecs {

    public static final int MAX_COLOURS = 20;
    public static final int MAX_COLOUR_LENGTH = 50;

    private CatalogueOfferingSpecs() {
    }

    /**
     * Case-insensitive enum lookup. null/blank gives null; an unknown value is a 400 that lists
     * the allowed values, e.g. "Invalid body type: TRUCK. Allowed: SEDAN, SUV, ...".
     */
    public static <E extends Enum<E>> E parseChoice(Class<E> type, String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalised = value.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        try {
            return Enum.valueOf(type, normalised);
        } catch (IllegalArgumentException e) {
            String allowed = Arrays.stream(type.getEnumConstants()).map(Enum::name).collect(Collectors.joining(", "));
            throw new InvalidInputException("Invalid " + label + ": " + value.trim() + ". Allowed: " + allowed);
        }
    }

    /** Trims, drops blanks and case-insensitive duplicates (first spelling wins), keeps order. */
    public static List<String> cleanColours(List<String> colours, String label) {
        if (colours == null) {
            return new ArrayList<>();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String colour : colours) {
            if (colour == null || colour.isBlank()) {
                continue;
            }
            String trimmed = colour.trim();
            if (trimmed.length() > MAX_COLOUR_LENGTH) {
                throw new InvalidInputException(label + " can be at most " + MAX_COLOUR_LENGTH + " characters: " + trimmed);
            }
            unique.putIfAbsent(trimmed.toLowerCase(), trimmed);
        }
        if (unique.size() > MAX_COLOURS) {
            throw new InvalidInputException("At most " + MAX_COLOURS + " " + label.toLowerCase() + "s");
        }
        return new ArrayList<>(unique.values());
    }

    /** Same codes as the vehicle checklist, minus the Modified section (a showroom car is stock). */
    public static Set<String> validateFeatures(Collection<String> codes) {
        Set<String> valid = VehicleFeatures.validateCodes(codes);
        List<String> modified = valid.stream()
                .filter(code -> VehicleFeatureOption.valueOf(code).getSection() == VehicleFeatureSection.MODIFIED)
                .toList();
        if (!modified.isEmpty()) {
            throw new InvalidInputException("Modified options don't apply to a showroom offering: "
                    + String.join(", ", modified));
        }
        return valid;
    }
}
