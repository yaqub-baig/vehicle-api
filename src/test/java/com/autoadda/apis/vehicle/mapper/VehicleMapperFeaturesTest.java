package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.clients.AuthClient;
import com.autoadda.apis.vehicle.clients.PartClient;
import com.autoadda.apis.vehicle.entity.CarRentalListing;
import com.autoadda.apis.vehicle.entity.VehicleDetails;
import com.autoadda.apis.vehicle.request.VehicleRegistrationRequest;
import com.autoadda.apis.vehicle.response.CarRentalListingResponse;
import com.autoadda.apis.vehicle.response.VehicleDetailResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Vehicle checklists are saved through create/update and shown on the vehicle and rental responses. */
@ExtendWith(MockitoExtension.class)
class VehicleMapperFeaturesTest {

    @Mock private PartClient partClient;
    @Mock private MediaFileMapper mediaFileMapper;
    @Mock private AuthClient identityClient;
    @InjectMocks private VehicleMapper mapper;

    private static VehicleRegistrationRequest createRequest() {
        VehicleRegistrationRequest r = new VehicleRegistrationRequest();
        r.setPolicyType("COMPREHENSIVE");
        r.setVehicleTypeCategory("PRIVATE");
        return r;
    }

    private static VehicleDetails vehicleWith(String... codes) {
        VehicleDetails v = new VehicleDetails();
        v.setFeatures(new HashSet<>(Set.of(codes)));
        v.setVehicleImages(new ArrayList<>());
        return v;
    }

    @Test
    void createStoresValidatedFeaturesAndNotes() {
        VehicleRegistrationRequest r = createRequest();
        r.setFeatures(List.of("sunroof", "ECU_TUNE"));
        r.setModificationNotes(" Stage 1 ");

        VehicleDetails v = mapper.toEntity(r);

        assertEquals(Set.of("SUNROOF", "ECU_TUNE"), v.getFeatures());
        assertEquals("Stage 1", v.getModificationNotes());
    }

    @Test
    void createWithoutFeaturesGivesEmptySet() {
        VehicleDetails v = mapper.toEntity(createRequest());
        assertNotNull(v.getFeatures());
        assertTrue(v.getFeatures().isEmpty());
        assertNull(v.getModificationNotes());
    }

    @Test
    void createRefusesUnknownFeature() {
        VehicleRegistrationRequest r = createRequest();
        r.setFeatures(List.of("WARP_DRIVE"));
        assertThrows(IllegalArgumentException.class, () -> mapper.toEntity(r));
    }

    @Test
    void updateWithNullFeaturesKeepsThem() {
        VehicleDetails v = vehicleWith("SUNROOF");
        v.setModificationNotes("Tuned");
        mapper.updateEntity(v, new VehicleRegistrationRequest());
        assertEquals(Set.of("SUNROOF"), v.getFeatures());
        assertEquals("Tuned", v.getModificationNotes());
    }

    @Test
    void updateWithEmptyListClearsAndEmptyNotesClear() {
        VehicleDetails v = vehicleWith("SUNROOF");
        v.setModificationNotes("Tuned");
        VehicleRegistrationRequest r = new VehicleRegistrationRequest();
        r.setFeatures(List.of());
        r.setModificationNotes("");
        mapper.updateEntity(v, r);
        assertTrue(v.getFeatures().isEmpty());
        assertNull(v.getModificationNotes());
    }

    @Test
    void updateWithNewListReplaces() {
        VehicleDetails v = vehicleWith("SUNROOF", "ABS");
        VehicleRegistrationRequest r = new VehicleRegistrationRequest();
        r.setFeatures(List.of("ALLOY_WHEELS"));
        mapper.updateEntity(v, r);
        assertEquals(Set.of("ALLOY_WHEELS"), v.getFeatures());
    }

    @Test
    void updateRefusingBadFeaturesLeavesStoredOnesAlone() {
        VehicleDetails v = vehicleWith("SUNROOF");
        VehicleRegistrationRequest r = new VehicleRegistrationRequest();
        r.setFeatures(List.of("LEATHER_SEATS", "FABRIC_SEATS"));
        assertThrows(IllegalArgumentException.class, () -> mapper.updateEntity(v, r));
        assertEquals(Set.of("SUNROOF"), v.getFeatures());
    }

    @Test
    void vehicleResponseGroupsFeaturesAndFlagsModified() {
        VehicleDetails v = vehicleWith("LEATHER_SEATS", "SUNROOF", "LOWERED_SUSPENSION");

        VehicleDetailResponse r = mapper.toResponse(v);

        assertEquals("LEATHER_SEATS", r.getFeatures().getInterior().get(0).getCode());
        assertEquals("SUNROOF", r.getFeatures().getExterior().get(0).getCode());
        assertTrue(r.getFeatures().getFeatures().isEmpty());
        assertEquals("LOWERED_SUSPENSION", r.getFeatures().getModified().get(0).getCode());
        assertTrue(r.getIsModified());
    }

    @Test
    void rentalCardCarriesVehicleFeatures() {
        CarRentalListing listing = new CarRentalListing();
        listing.setId(1L);

        CarRentalListingResponse card = new CarRentalListingMapper().toResponse(listing, vehicleWith("ECU_TUNE"));

        assertEquals("ECU_TUNE", card.getVehicleFeatures().getModified().get(0).getCode());
        assertTrue(card.getVehicleIsModified());
    }
}
