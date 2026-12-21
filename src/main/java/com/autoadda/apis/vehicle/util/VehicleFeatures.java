package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.enums.VehicleFeatureOption;
import com.autoadda.apis.vehicle.enums.VehicleFeatureSection;
import com.autoadda.apis.vehicle.response.VehicleFeatureItem;
import com.autoadda.apis.vehicle.response.VehicleFeatureSectionResponse;
import com.autoadda.apis.vehicle.response.VehicleFeaturesResponse;

import java.util.*;
import java.util.stream.Collectors;

/** Validation and response building for a vehicle's Interior / Exterior / Features / Modified checklists. */
public final class VehicleFeatures {

    public static final int MAX_FEATURES = 100;
    public static final int MAX_NOTES_LENGTH = 500;

    private VehicleFeatures() {
    }

    /**
     * Normalises (trim, upper-case, de-duplicate) and validates the submitted codes.
     * Throws IllegalArgumentException (a 400) for unknown codes, two options of one single-choice
     * group, or more than {@link #MAX_FEATURES} codes.
     */
    public static Set<String> validateCodes(Collection<String> codes) {
        if (codes == null) {
            return new LinkedHashSet<>();
        }
        Set<String> normalised = new LinkedHashSet<>();
        for (String code : codes) {
            if (code == null || code.isBlank()) {
                continue;
            }
            VehicleFeatureOption option = VehicleFeatureOption.fromCode(code)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown feature: " + code.trim()));
            normalised.add(option.name());
        }
        if (normalised.size() > MAX_FEATURES) {
            throw new IllegalArgumentException("A vehicle can have at most " + MAX_FEATURES + " features");
        }
        Map<String, List<VehicleFeatureOption>> byGroup = normalised.stream()
                .map(VehicleFeatureOption::valueOf)
                .filter(o -> o.getGroup() != null)
                .collect(Collectors.groupingBy(VehicleFeatureOption::getGroup, LinkedHashMap::new, Collectors.toList()));
        for (List<VehicleFeatureOption> chosen : byGroup.values()) {
            if (chosen.size() > 1) {
                throw new IllegalArgumentException("Choose only one of: "
                        + chosen.stream().map(VehicleFeatureOption::getLabel).collect(Collectors.joining(", ")));
            }
        }
        return normalised;
    }

    /** Trims the notes; blank becomes null. Over {@link #MAX_NOTES_LENGTH} characters is a 400. */
    public static String validateNotes(String notes) {
        if (notes == null || notes.isBlank()) {
            return null;
        }
        String trimmed = notes.trim();
        if (trimmed.length() > MAX_NOTES_LENGTH) {
            throw new IllegalArgumentException("Modification notes can be at most " + MAX_NOTES_LENGTH + " characters");
        }
        return trimmed;
    }

    /** Groups stored codes by section, in checklist order. Codes no longer in the enum are skipped. */
    public static VehicleFeaturesResponse toResponse(Collection<String> codes) {
        VehicleFeaturesResponse response = new VehicleFeaturesResponse();
        if (codes == null || codes.isEmpty()) {
            return response;
        }
        Set<VehicleFeatureOption> options = codes.stream()
                .map(VehicleFeatureOption::fromCode)
                .flatMap(Optional::stream)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(VehicleFeatureOption.class)));
        for (VehicleFeatureOption option : options) {
            listFor(response, option.getSection()).add(toItem(option));
        }
        return response;
    }

    /** True when any Modified option is ticked or modification notes are given. */
    public static boolean isModified(Collection<String> codes, String modificationNotes) {
        if (modificationNotes != null && !modificationNotes.isBlank()) {
            return true;
        }
        return codes != null && codes.stream()
                .map(VehicleFeatureOption::fromCode)
                .flatMap(Optional::stream)
                .anyMatch(o -> o.getSection() == VehicleFeatureSection.MODIFIED);
    }

    /** The full checklist, section by section, for the app to render. */
    public static List<VehicleFeatureSectionResponse> catalogue() {
        List<VehicleFeatureSectionResponse> sections = new ArrayList<>();
        for (VehicleFeatureSection section : VehicleFeatureSection.values()) {
            List<VehicleFeatureItem> items = Arrays.stream(VehicleFeatureOption.values())
                    .filter(o -> o.getSection() == section)
                    .map(VehicleFeatures::toItem)
                    .toList();
            sections.add(new VehicleFeatureSectionResponse(section, section.getLabel(), items));
        }
        return sections;
    }

    private static VehicleFeatureItem toItem(VehicleFeatureOption option) {
        return new VehicleFeatureItem(option.name(), option.getLabel(), option.getGroup());
    }

    private static List<VehicleFeatureItem> listFor(VehicleFeaturesResponse response, VehicleFeatureSection section) {
        return switch (section) {
            case INTERIOR -> response.getInterior();
            case EXTERIOR -> response.getExterior();
            case FEATURES -> response.getFeatures();
            case MODIFIED -> response.getModified();
        };
    }
}
