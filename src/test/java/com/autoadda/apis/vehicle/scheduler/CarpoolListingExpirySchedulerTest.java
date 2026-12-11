package com.autoadda.apis.vehicle.scheduler;

import com.autoadda.apis.vehicle.dao.CarpoolConnectionRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.entity.VehicleDetails;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService.HoldType;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService.VehicleHold;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarpoolListingExpirySchedulerTest {

    @Mock private CarpoolListingRepository listingRepository;
    @Mock private CarpoolConnectionRepository connectionRepository;
    @Mock private VehicleAvailabilityService availabilityService;
    @InjectMocks private CarpoolListingExpiryScheduler scheduler;

    private final LocalDateTime earlierToday = LocalDateTime.now().minusMinutes(30);

    @BeforeEach
    void setUp() {
        lenient().when(listingRepository.findFullRecurringListingsDue(any(), any())).thenReturn(List.of());
        lenient().when(listingRepository.findExpiredRecurringListingsToRevive(any())).thenReturn(List.of());
        lenient().when(availabilityService.findHoldByOtherThan(any(), any())).thenReturn(Optional.empty());
    }

    private CarpoolListing listing(CarpoolFrequency f, CarpoolListingStatus status, Integer seats) {
        return CarpoolListing.builder().id(1L).frequency(f).status(status).availableSeats(seats)
                .travelDateTime(earlierToday).build();
    }

    @Test
    void dailyListingStaysActiveWithNextTrip() {
        CarpoolListing daily = listing(CarpoolFrequency.DAILY, CarpoolListingStatus.ACTIVE, 2);
        when(listingRepository.findByStatusAndTravelDateTimeBeforeAndIsDeletedFalse(eq(CarpoolListingStatus.ACTIVE), any()))
                .thenReturn(List.of(daily));

        scheduler.expireStaleListingsAndConnections();

        assertEquals(CarpoolListingStatus.ACTIVE, daily.getStatus());
        assertEquals(earlierToday.plusDays(1), daily.getTravelDateTime());
        assertEquals(2, daily.getAvailableSeats());
        verify(listingRepository).save(daily);
    }

    @Test
    void oneTimeListingExpires() {
        CarpoolListing once = listing(CarpoolFrequency.ONE_TIME, CarpoolListingStatus.ACTIVE, 2);
        when(listingRepository.findByStatusAndTravelDateTimeBeforeAndIsDeletedFalse(eq(CarpoolListingStatus.ACTIVE), any()))
                .thenReturn(List.of(once));

        scheduler.expireStaleListingsAndConnections();

        assertEquals(CarpoolListingStatus.EXPIRED, once.getStatus());
        assertEquals(earlierToday, once.getTravelDateTime());
    }

    @Test
    void dailyListingPastEndDateExpires() {
        CarpoolListing daily = listing(CarpoolFrequency.DAILY, CarpoolListingStatus.ACTIVE, 2);
        daily.setRecurrenceEndDate(earlierToday.toLocalDate());
        when(listingRepository.findByStatusAndTravelDateTimeBeforeAndIsDeletedFalse(eq(CarpoolListingStatus.ACTIVE), any()))
                .thenReturn(List.of(daily));

        scheduler.expireStaleListingsAndConnections();

        assertEquals(CarpoolListingStatus.EXPIRED, daily.getStatus());
    }

    @Test
    void fullyBookedDailyRideStaysCompletedButMovesToNextTrip() {
        CarpoolListing full = listing(CarpoolFrequency.DAILY, CarpoolListingStatus.COMPLETED, 0);
        when(listingRepository.findByStatusAndTravelDateTimeBeforeAndIsDeletedFalse(eq(CarpoolListingStatus.ACTIVE), any()))
                .thenReturn(List.of());
        when(listingRepository.findFullRecurringListingsDue(any(), any(LocalDate.class))).thenReturn(List.of(full));

        scheduler.expireStaleListingsAndConnections();

        assertEquals(CarpoolListingStatus.COMPLETED, full.getStatus());
        assertEquals(earlierToday.plusDays(1), full.getTravelDateTime());
        assertEquals(0, full.getAvailableSeats());
        verify(listingRepository).save(full);
    }

    @Test
    void expiredDailyListingIsRevivedOnItsNextTrip() {
        // Like listing 3: DAILY, expired weeks ago by the old sweep.
        LocalDateTime longAgo = earlierToday.minusDays(70);
        CarpoolListing daily = listing(CarpoolFrequency.DAILY, CarpoolListingStatus.EXPIRED, 4);
        daily.setTravelDateTime(longAgo);
        when(listingRepository.findExpiredRecurringListingsToRevive(any())).thenReturn(List.of(daily));

        scheduler.expireStaleListingsAndConnections();

        assertEquals(CarpoolListingStatus.ACTIVE, daily.getStatus());
        assertTrue(daily.getTravelDateTime().isAfter(LocalDateTime.now()));
        assertEquals(longAgo.toLocalTime(), daily.getTravelDateTime().toLocalTime());
        verify(listingRepository).save(daily);
    }

    @Test
    void expiredRepeatingListingWhoseSeriesEndedStaysExpired() {
        // The query also lets in a series that ends today; if today's trip already passed it stays EXPIRED.
        CarpoolListing daily = listing(CarpoolFrequency.DAILY, CarpoolListingStatus.EXPIRED, 2);
        daily.setRecurrenceEndDate(earlierToday.toLocalDate());
        when(listingRepository.findExpiredRecurringListingsToRevive(any())).thenReturn(List.of(daily));

        scheduler.expireStaleListingsAndConnections();

        assertEquals(CarpoolListingStatus.EXPIRED, daily.getStatus());
        verify(listingRepository, never()).save(daily);
    }

    @Test
    void expiredRepeatingListingComesBackPausedWhileVehicleIsLentOut() {
        CarpoolListing weekly = listing(CarpoolFrequency.WEEKLY, CarpoolListingStatus.EXPIRED, 3);
        weekly.setUserId(4);
        weekly.setVehicleDetails(VehicleDetails.builder().id(77).build());
        when(listingRepository.findExpiredRecurringListingsToRevive(any())).thenReturn(List.of(weekly));
        when(availabilityService.findHoldByOtherThan(77, 4))
                .thenReturn(Optional.of(new VehicleHold(HoldType.BORROWED, 9, 4)));

        scheduler.expireStaleListingsAndConnections();

        assertEquals(CarpoolListingStatus.PAUSED, weekly.getStatus());
        assertEquals(VehicleAvailabilityService.LENT_OUT_MESSAGE, weekly.getPausedReason());
        assertEquals(earlierToday.plusWeeks(1), weekly.getTravelDateTime());
    }
}
