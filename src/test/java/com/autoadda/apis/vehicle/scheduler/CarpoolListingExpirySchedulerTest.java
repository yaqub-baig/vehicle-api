package com.autoadda.apis.vehicle.scheduler;

import com.autoadda.apis.vehicle.dao.CarpoolConnectionRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarpoolListingExpirySchedulerTest {

    @Mock private CarpoolListingRepository listingRepository;
    @Mock private CarpoolConnectionRepository connectionRepository;
    @InjectMocks private CarpoolListingExpiryScheduler scheduler;

    private final LocalDateTime earlierToday = LocalDateTime.now().minusMinutes(30);

    @BeforeEach
    void setUp() {
        lenient().when(listingRepository.findFullRecurringListingsDue(any(), any())).thenReturn(List.of());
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
}
