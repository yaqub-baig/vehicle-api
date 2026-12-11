package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.dao.VehicleDetailsRepository;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.entity.VehicleDetails;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.mapper.CarpoolListingMapper;
import com.autoadda.apis.vehicle.request.CarpoolListingRequest;
import com.autoadda.apis.vehicle.response.GenericResponse;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService.HoldType;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService.VehicleHold;
import com.autoadda.apis.vehicle.service.impl.CarpoolListingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Who may put a vehicle on a carpool listing while it is lent or rented out. */
@ExtendWith(MockitoExtension.class)
class CarpoolListingVehicleUseTest {

    private static final Integer VEHICLE_ID = 10;
    private static final Integer OWNER_ID = 1;
    private static final Integer BORROWER_ID = 2;
    private static final Integer STRANGER_ID = 9;

    @Mock private CarpoolListingRepository listingRepository;
    @Mock private CarpoolListingMapper listingMapper;
    @Mock private VehicleDetailsRepository vehicleDetailsRepository;
    @Mock private VehicleAvailabilityService availabilityService;

    private CarpoolListingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CarpoolListingServiceImpl(listingRepository, listingMapper, vehicleDetailsRepository, availabilityService);
        lenient().when(vehicleDetailsRepository.findById(VEHICLE_ID))
                .thenReturn(Optional.of(VehicleDetails.builder().id(VEHICLE_ID).customerId(OWNER_ID).build()));
        lenient().when(listingMapper.toEntity(any(), any())).thenReturn(new CarpoolListing());
        lenient().when(listingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static CarpoolListingRequest offer() {
        CarpoolListingRequest req = new CarpoolListingRequest();
        req.setType(CarpoolListingType.OFFER);
        req.setTravelDateTime(LocalDateTime.now().plusDays(1));
        req.setAvailableSeats(3);
        req.setVehicleDetailsId(VEHICLE_ID);
        return req;
    }

    private void lentToBorrower() {
        when(availabilityService.findHoldByOtherThan(VEHICLE_ID, OWNER_ID))
                .thenReturn(Optional.of(new VehicleHold(HoldType.BORROWED, BORROWER_ID, OWNER_ID)));
    }

    @Test
    void borrowerCanOfferCarpoolWithBorrowedVehicle() {
        lentToBorrower();
        assertEquals("201", service.createListing(offer(), BORROWER_ID).getCode());
    }

    @Test
    void ownerCannotOfferCarpoolWhileLentOut() {
        lentToBorrower();
        GenericResponse res = service.createListing(offer(), OWNER_ID);
        assertEquals("400", res.getCode());
        assertEquals(VehicleAvailabilityService.LENT_OUT_MESSAGE, res.getMessage());
        verify(listingRepository, never()).save(any());
    }

    @Test
    void ownerCanOfferCarpoolWhenVehicleIsHome() {
        assertEquals("201", service.createListing(offer(), OWNER_ID).getCode());
    }

    @Test
    void strangerCannotUseSomeoneElsesVehicle() {
        GenericResponse res = service.createListing(offer(), STRANGER_ID);
        assertEquals("403", res.getCode());
        verify(listingRepository, never()).save(any());
    }

    @Test
    void listingWithoutVehicleIsUnaffected() {
        CarpoolListingRequest req = offer();
        req.setVehicleDetailsId(null);
        assertEquals("201", service.createListing(req, STRANGER_ID).getCode());
        verifyNoInteractions(availabilityService);
    }

    @Test
    void pausedListingCanBeCancelled() {
        CarpoolListing paused = CarpoolListing.builder().id(5L).userId(OWNER_ID)
                .status(CarpoolListingStatus.PAUSED).pausedReason(VehicleAvailabilityService.LENT_OUT_MESSAGE).build();
        when(listingRepository.findByIdAndIsDeletedFalse(5L)).thenReturn(Optional.of(paused));

        assertEquals("200", service.cancelListing(5L, OWNER_ID).getCode());
        assertEquals(CarpoolListingStatus.CANCELLED, paused.getStatus());
        assertNull(paused.getPausedReason());
    }

    @Test
    void pausedListingCannotBeCompleted() {
        CarpoolListing paused = CarpoolListing.builder().id(5L).userId(OWNER_ID).status(CarpoolListingStatus.PAUSED).build();
        when(listingRepository.findByIdAndIsDeletedFalse(5L)).thenReturn(Optional.of(paused));

        assertEquals("400", service.completeListing(5L, OWNER_ID).getCode());
    }

    @Test
    void recurrenceEndDateBeforeFirstTripIsRejected() {
        CarpoolListingRequest req = offer();
        req.setVehicleDetailsId(null);
        req.setFrequency(com.autoadda.apis.vehicle.enums.CarpoolFrequency.DAILY);
        req.setRecurrenceEndDate(req.getTravelDateTime().toLocalDate().minusDays(1));

        GenericResponse res = service.createListing(req, OWNER_ID);

        assertEquals("400", res.getCode());
        assertEquals("Recurrence end date can't be before the first trip date", res.getMessage());
        verify(listingRepository, never()).save(any());
    }
}
