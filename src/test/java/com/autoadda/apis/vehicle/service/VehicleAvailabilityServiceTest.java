package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.dao.CarRentalListingRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.dao.RentalCycleRepository;
import com.autoadda.apis.vehicle.dao.VehicleBorrowingRepository;
import com.autoadda.apis.vehicle.entity.CarRentalListing;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.entity.RentalCycle;
import com.autoadda.apis.vehicle.entity.VehicleBorrowing;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.RentalListingStatus;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService.HoldType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleAvailabilityServiceTest {

    private static final Integer VEHICLE_ID = 10;
    private static final Integer OWNER_ID = 1;
    private static final Integer BORROWER_ID = 2;
    private static final Integer RENTER_ID = 3;

    @Mock private VehicleBorrowingRepository borrowingRepository;
    @Mock private RentalCycleRepository cycleRepository;
    @Mock private CarRentalListingRepository rentalListingRepository;
    @Mock private CarpoolListingRepository carpoolListingRepository;

    private VehicleAvailabilityService service;

    @BeforeEach
    void setUp() {
        service = new VehicleAvailabilityService(borrowingRepository, cycleRepository,
                rentalListingRepository, carpoolListingRepository);
        lenient().when(borrowingRepository.findByVehicleIdAndStatusInAndIsDeletedFalse(anyInt(), anyList()))
                .thenReturn(Optional.empty());
        lenient().when(cycleRepository.findFirstByVehicleIdAndStatusInAndIsDeletedFalse(anyInt(), anyList()))
                .thenReturn(Optional.empty());
    }

    private void lentTo(Integer borrowerId) {
        when(borrowingRepository.findByVehicleIdAndStatusInAndIsDeletedFalse(VEHICLE_ID,
                VehicleAvailabilityService.OUT_BORROWING_STATUSES))
                .thenReturn(Optional.of(VehicleBorrowing.builder()
                        .vehicleId(VEHICLE_ID).ownerId(OWNER_ID).borrowerId(borrowerId).build()));
    }

    private void rentedTo(Integer renterId) {
        when(cycleRepository.findFirstByVehicleIdAndStatusInAndIsDeletedFalse(VEHICLE_ID,
                VehicleAvailabilityService.OUT_RENTAL_STATUSES))
                .thenReturn(Optional.of(RentalCycle.builder()
                        .vehicleId(VEHICLE_ID).ownerId(OWNER_ID).renterId(renterId).build()));
    }

    @Test
    void noHoldWhenNothingOpen() {
        assertTrue(service.findHold(VEHICLE_ID).isEmpty());
    }

    @Test
    void borrowedVehicleIsHeldByBorrower() {
        lentTo(BORROWER_ID);
        var hold = service.findHold(VEHICLE_ID).orElseThrow();
        assertEquals(HoldType.BORROWED, hold.type());
        assertEquals(BORROWER_ID, hold.holderId());
        assertEquals(VehicleAvailabilityService.LENT_OUT_MESSAGE, hold.message());
    }

    @Test
    void rentedVehicleIsHeldByRenter() {
        rentedTo(RENTER_ID);
        var hold = service.findHold(VEHICLE_ID).orElseThrow();
        assertEquals(HoldType.RENTED, hold.type());
        assertEquals(RENTER_ID, hold.holderId());
    }

    @Test
    void ownerHoldingOwnVehicleDoesNotCountAsOut() {
        lentTo(OWNER_ID);
        assertTrue(service.findHoldByOtherThan(VEHICLE_ID, OWNER_ID).isEmpty());
    }

    @Test
    void pausePausesOwnersActiveListingsWithReason() {
        lentTo(BORROWER_ID);
        CarRentalListing rental = CarRentalListing.builder().vehicleId(VEHICLE_ID).status(RentalListingStatus.ACTIVE).build();
        CarpoolListing carpool = CarpoolListing.builder().userId(OWNER_ID).status(CarpoolListingStatus.ACTIVE).build();
        when(rentalListingRepository.findByVehicleIdAndStatusAndIsDeletedFalse(VEHICLE_ID, RentalListingStatus.ACTIVE))
                .thenReturn(List.of(rental));
        when(carpoolListingRepository.findByVehicleDetails_IdAndUserIdAndStatusAndIsDeletedFalse(
                VEHICLE_ID, OWNER_ID, CarpoolListingStatus.ACTIVE)).thenReturn(List.of(carpool));

        service.pauseOwnerListings(VEHICLE_ID);

        assertEquals(RentalListingStatus.PAUSED, rental.getStatus());
        assertEquals(VehicleAvailabilityService.LENT_OUT_MESSAGE, rental.getPausedReason());
        assertEquals(CarpoolListingStatus.PAUSED, carpool.getStatus());
        assertEquals(VehicleAvailabilityService.LENT_OUT_MESSAGE, carpool.getPausedReason());
    }

    @Test
    void pauseDoesNothingWhenOwnerHoldsIt() {
        lentTo(OWNER_ID);
        service.pauseOwnerListings(VEHICLE_ID);
        verifyNoInteractions(rentalListingRepository, carpoolListingRepository);
    }

    @Test
    void resumeRestoresSystemPausedListingsAndExpiresPastCarpools() {
        CarRentalListing rental = CarRentalListing.builder().vehicleId(VEHICLE_ID)
                .status(RentalListingStatus.PAUSED).pausedReason("x").build();
        CarpoolListing future = CarpoolListing.builder().status(CarpoolListingStatus.PAUSED).pausedReason("x")
                .travelDateTime(LocalDateTime.now().plusDays(1)).build();
        CarpoolListing past = CarpoolListing.builder().status(CarpoolListingStatus.PAUSED).pausedReason("x")
                .travelDateTime(LocalDateTime.now().minusDays(1)).build();
        when(rentalListingRepository.findByVehicleIdAndStatusAndPausedReasonIsNotNullAndIsDeletedFalse(
                VEHICLE_ID, RentalListingStatus.PAUSED)).thenReturn(List.of(rental));
        when(carpoolListingRepository.findByVehicleDetails_IdAndStatusAndPausedReasonIsNotNullAndIsDeletedFalse(
                VEHICLE_ID, CarpoolListingStatus.PAUSED)).thenReturn(List.of(future, past));

        service.resumeOwnerListings(VEHICLE_ID);

        assertEquals(RentalListingStatus.ACTIVE, rental.getStatus());
        assertNull(rental.getPausedReason());
        assertEquals(CarpoolListingStatus.ACTIVE, future.getStatus());
        assertEquals(CarpoolListingStatus.EXPIRED, past.getStatus());
        assertNull(future.getPausedReason());
    }

    @Test
    void resumeKeepsRentalPausedIfAnotherIsAlreadyActive() {
        CarRentalListing rental = CarRentalListing.builder().vehicleId(VEHICLE_ID)
                .status(RentalListingStatus.PAUSED).pausedReason("x").build();
        when(rentalListingRepository.findByVehicleIdAndStatusAndPausedReasonIsNotNullAndIsDeletedFalse(
                VEHICLE_ID, RentalListingStatus.PAUSED)).thenReturn(List.of(rental));
        when(rentalListingRepository.existsByVehicleIdAndStatusAndIsDeletedFalse(VEHICLE_ID, RentalListingStatus.ACTIVE))
                .thenReturn(true);

        service.resumeOwnerListings(VEHICLE_ID);

        assertEquals(RentalListingStatus.PAUSED, rental.getStatus());
        assertNull(rental.getPausedReason());
    }

    @Test
    void resumeDoesNothingWhileStillOut() {
        rentedTo(RENTER_ID);
        service.resumeOwnerListings(VEHICLE_ID);
        verifyNoInteractions(rentalListingRepository, carpoolListingRepository);
    }

    @Test
    void resumeRollsRepeatingCarpoolToNextTripInsteadOfExpiring() {
        LocalDateTime yesterday8am = LocalDateTime.now().minusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0);
        CarpoolListing daily = CarpoolListing.builder().status(CarpoolListingStatus.PAUSED).pausedReason("x")
                .frequency(com.autoadda.apis.vehicle.enums.CarpoolFrequency.DAILY).travelDateTime(yesterday8am).build();
        when(carpoolListingRepository.findByVehicleDetails_IdAndStatusAndPausedReasonIsNotNullAndIsDeletedFalse(
                VEHICLE_ID, CarpoolListingStatus.PAUSED)).thenReturn(List.of(daily));

        service.resumeOwnerListings(VEHICLE_ID);

        assertEquals(CarpoolListingStatus.ACTIVE, daily.getStatus());
        assertTrue(daily.getTravelDateTime().isAfter(LocalDateTime.now()));
        assertEquals(8, daily.getTravelDateTime().getHour());
    }
}
