package com.autoadda.apis.vehicle.util;

import com.autoadda.apis.vehicle.enums.CatalogueDrivetrain;
import com.autoadda.apis.vehicle.enums.CatalogueFuelType;
import com.autoadda.apis.vehicle.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class CatalogueOfferingSpecsTest {

    @Test
    void choiceIsCaseInsensitiveAndAcceptsSpacesOrDashes() {
        assertEquals(CatalogueFuelType.PLUG_IN_HYBRID,
                CatalogueOfferingSpecs.parseChoice(CatalogueFuelType.class, " plug-in hybrid ", "fuel type"));
        assertEquals(CatalogueDrivetrain.FOUR_WD,
                CatalogueOfferingSpecs.parseChoice(CatalogueDrivetrain.class, "four_wd", "drivetrain"));
    }

    @Test
    void blankChoiceIsNull() {
        assertNull(CatalogueOfferingSpecs.parseChoice(CatalogueFuelType.class, null, "fuel type"));
        assertNull(CatalogueOfferingSpecs.parseChoice(CatalogueFuelType.class, "  ", "fuel type"));
    }

    @Test
    void unknownChoiceListsAllowedValues() {
        InvalidInputException ex = assertThrows(InvalidInputException.class,
                () -> CatalogueOfferingSpecs.parseChoice(CatalogueFuelType.class, "steam", "fuel type"));
        assertEquals("Invalid fuel type: steam. Allowed: PETROL, DIESEL, HYBRID, PLUG_IN_HYBRID, ELECTRIC",
                ex.getMessage());
    }

    @Test
    void coloursAreTrimmedAndDeduplicatedKeepingOrder() {
        List<String> colours = CatalogueOfferingSpecs.cleanColours(
                Arrays.asList(" Carbon Black ", "Mineral White", "carbon black", "", null), "Exterior colour");
        assertEquals(List.of("Carbon Black", "Mineral White"), colours);
    }

    @Test
    void nullColoursGiveEmptyList() {
        assertTrue(CatalogueOfferingSpecs.cleanColours(null, "Exterior colour").isEmpty());
    }

    @Test
    void tooLongOrTooManyColoursAreRefused() {
        assertThrows(InvalidInputException.class,
                () -> CatalogueOfferingSpecs.cleanColours(List.of("x".repeat(51)), "Exterior colour"));
        List<String> many = IntStream.range(0, 21).mapToObj(i -> "Colour " + i).toList();
        assertThrows(InvalidInputException.class,
                () -> CatalogueOfferingSpecs.cleanColours(many, "Exterior colour"));
    }

    @Test
    void featuresUseTheVehicleChecklist() {
        assertEquals(Set.of("SUNROOF", "LEATHER_SEATS", "REAR_CAMERA"),
                CatalogueOfferingSpecs.validateFeatures(List.of("sunroof", "LEATHER_SEATS", "REAR_CAMERA")));
        assertThrows(IllegalArgumentException.class,
                () -> CatalogueOfferingSpecs.validateFeatures(List.of("WARP_DRIVE")));
    }

    @Test
    void modifiedFeaturesAreRefused() {
        InvalidInputException ex = assertThrows(InvalidInputException.class,
                () -> CatalogueOfferingSpecs.validateFeatures(List.of("SUNROOF", "ECU_TUNE")));
        assertEquals("Modified options don't apply to a showroom offering: ECU_TUNE", ex.getMessage());
    }
}
