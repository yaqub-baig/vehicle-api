package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.clients.AuthClient;
import com.autoadda.apis.vehicle.dao.CarpoolRatingRepository;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.entity.VehicleDetails;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.response.CarpoolListingResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Carpool cards show the vehicle's checklist and whether it is modified. */
@ExtendWith(MockitoExtension.class)
class CarpoolListingMapperFeaturesTest {

    @Mock private AuthClient authClient;
    @Mock private CarpoolRatingRepository ratingRepository;
    @Mock private MediaFileMapper mediaFileMapper;
    @InjectMocks private CarpoolListingMapper mapper;

    @Test
    void cardCarriesVehicleFeaturesAndModifiedFlag() {
        VehicleDetails vehicle = new VehicleDetails();
        vehicle.setId(253);
        vehicle.setFeatures(new HashSet<>(Set.of("SUNROOF", "REAR_CAMERA", "BODY_KIT")));
        CarpoolListing listing = CarpoolListing.builder().id(1L).userId(4)
                .type(CarpoolListingType.OFFER).vehicleDetails(vehicle).build();

        CarpoolListingResponse card = mapper.toResponseList(List.of(listing)).get(0);

        assertEquals("SUNROOF", card.getVehicleDetails().getFeatures().getExterior().get(0).getCode());
        assertEquals("REAR_CAMERA", card.getVehicleDetails().getFeatures().getFeatures().get(0).getCode());
        assertEquals("BODY_KIT", card.getVehicleDetails().getFeatures().getModified().get(0).getCode());
        assertTrue(card.getVehicleDetails().getIsModified());
    }

    @Test
    void vehicleWithoutFeaturesIsNotModified() {
        VehicleDetails vehicle = new VehicleDetails();
        vehicle.setId(253);
        CarpoolListing listing = CarpoolListing.builder().id(1L).userId(4)
                .type(CarpoolListingType.OFFER).vehicleDetails(vehicle).build();

        CarpoolListingResponse card = mapper.toResponseList(List.of(listing)).get(0);

        assertTrue(card.getVehicleDetails().getFeatures().getInterior().isEmpty());
        assertFalse(card.getVehicleDetails().getIsModified());
    }
}
