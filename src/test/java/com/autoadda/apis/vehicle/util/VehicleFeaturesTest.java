package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.enums.VehicleFeatureOption;
import com.autoadda.apis.vehicle.enums.VehicleFeatureSection;
import com.autoadda.apis.vehicle.response.VehicleFeatureItem;
import com.autoadda.apis.vehicle.response.VehicleFeatureSectionResponse;
import com.autoadda.apis.vehicle.response.VehicleFeaturesResponse;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class VehicleFeaturesTest {

    @Test
    void codesAreTrimmedUpperCasedAndDeduplicated() {
        Set<String> codes = VehicleFeatures.validateCodes(
                Arrays.asList(" sunroof", "SUNROOF", "Rear_Camera", "", null));
        assertEquals(new LinkedHashSet<>(List.of("SUNROOF", "REAR_CAMERA")), codes);
    }

    @Test
    void nullOrEmptyListGivesNoFeatures() {
        assertTrue(VehicleFeatures.validateCodes(null).isEmpty());
        assertTrue(VehicleFeatures.validateCodes(List.of()).isEmpty());
    }

    @Test
    void unknownCodeIsRefused() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> VehicleFeatures.validateCodes(List.of("SUNROOF", "FLUX_CAPACITOR")));
        assertEquals("Unknown feature: FLUX_CAPACITOR", ex.getMessage());
    }

    @Test
    void twoOptionsOfOneSingleChoiceGroupAreRefused() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> VehicleFeatures.validateCodes(List.of("LEATHER_SEATS", "FABRIC_SEATS")));
        assertEquals("Choose only one of: Leather seats, Fabric seats", ex.getMessage());
    }

    @Test
    void oneOptionPerGroupIsFine() {
        assertEquals(2, VehicleFeatures.validateCodes(List.of("LEATHER_SEATS", "LED_HEADLIGHTS")).size());
    }

    @Test
    void notesAreTrimmedBlankClearsAndTooLongIsRefused() {
        assertEquals("Stage 1 tune", VehicleFeatures.validateNotes("  Stage 1 tune "));
        assertNull(VehicleFeatures.validateNotes("   "));
        assertNull(VehicleFeatures.validateNotes(null));
        assertThrows(IllegalArgumentException.class, () -> VehicleFeatures.validateNotes("x".repeat(501)));
    }

    @Test
    void responseGroupsBySectionAndSkipsRetiredCodes() {
        VehicleFeaturesResponse r = VehicleFeatures.toResponse(
                Set.of("SUNROOF", "LEATHER_SEATS", "REAR_CAMERA", "ECU_TUNE", "RETIRED_OPTION"));
        assertEquals(List.of("LEATHER_SEATS"), codes(r.getInterior()));
        assertEquals(List.of("SUNROOF"), codes(r.getExterior()));
        assertEquals(List.of("REAR_CAMERA"), codes(r.getFeatures()));
        assertEquals(List.of("ECU_TUNE"), codes(r.getModified()));
        assertEquals("Leather seats", r.getInterior().get(0).getLabel());
        assertEquals("SEATS", r.getInterior().get(0).getGroup());
    }

    @Test
    void emptyResponseHasEveryListPresent() {
        VehicleFeaturesResponse r = VehicleFeatures.toResponse(null);
        assertNotNull(r.getInterior());
        assertNotNull(r.getExterior());
        assertNotNull(r.getFeatures());
        assertNotNull(r.getModified());
    }

    @Test
    void modifiedWhenAModifiedOptionOrNotesArePresent() {
        assertTrue(VehicleFeatures.isModified(Set.of("ECU_TUNE"), null));
        assertTrue(VehicleFeatures.isModified(Set.of(), "New exhaust"));
        assertFalse(VehicleFeatures.isModified(Set.of("SUNROOF"), " "));
        assertFalse(VehicleFeatures.isModified(null, null));
    }

    @Test
    void catalogueListsEverySectionInOrderWithAllOptions() {
        List<VehicleFeatureSectionResponse> sections = VehicleFeatures.catalogue();
        assertEquals(List.of(VehicleFeatureSection.values()),
                sections.stream().map(VehicleFeatureSectionResponse::getSection).toList());
        int total = sections.stream().mapToInt(s -> s.getOptions().size()).sum();
        assertEquals(VehicleFeatureOption.values().length, total);
    }

    @Test
    void everySingleChoiceGroupHasAtLeastTwoOptionsInOneSection() {
        Map<String, List<VehicleFeatureOption>> groups = Arrays.stream(VehicleFeatureOption.values())
                .filter(o -> o.getGroup() != null)
                .collect(Collectors.groupingBy(VehicleFeatureOption::getGroup));
        assertFalse(groups.isEmpty());
        groups.forEach((group, options) -> {
            assertTrue(options.size() >= 2, group);
            assertEquals(1, options.stream().map(VehicleFeatureOption::getSection).distinct().count(), group);
        });
    }

    @Test
    void everyCodeFitsTheColumnAndTheCap() {
        assertTrue(Arrays.stream(VehicleFeatureOption.values()).allMatch(o -> o.name().length() <= 50));
        assertTrue(VehicleFeatureOption.values().length <= VehicleFeatures.MAX_FEATURES);
    }

    private static List<String> codes(List<VehicleFeatureItem> items) {
        return items.stream().map(VehicleFeatureItem::getCode).toList();
    }
}
