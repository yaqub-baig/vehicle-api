package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.dao.CarpoolConnectionRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.dao.CarpoolRatingRepository;
import com.autoadda.apis.vehicle.entity.CarpoolConnection;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.entity.CarpoolRating;
import com.autoadda.apis.vehicle.enums.CarpoolConnectionStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolRatingRole;
import com.autoadda.apis.vehicle.request.CarpoolRatingRequest;
import com.autoadda.apis.vehicle.response.CarpoolRatingResponse;
import com.autoadda.apis.vehicle.response.CarpoolRatingStatusResponse;
import com.autoadda.apis.vehicle.response.GenericResponse;
import com.autoadda.apis.vehicle.service.impl.CarpoolNotificationService;
import com.autoadda.apis.vehicle.service.impl.CarpoolRatingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarpoolRatingServiceImplTest {

    private static final int DRIVER = 10;
    private static final int PASSENGER = 20;
    private static final long CONNECTION_ID = 5L;

    @Mock private CarpoolConnectionRepository connectionRepository;
    @Mock private CarpoolListingRepository listingRepository;
    @Mock private CarpoolRatingRepository ratingRepository;
    @Mock private CarpoolNotificationService notificationService;
    @InjectMocks private CarpoolRatingServiceImpl service;

    private CarpoolConnection connection;

    @BeforeEach
    void setUp() {
        // The passenger's SEEKER listing (1) asked to join the driver's OFFER (2); the first trip was an hour ago.
        CarpoolListing seeker = CarpoolListing.builder().id(1L).userId(PASSENGER).type(CarpoolListingType.SEEKER).build();
        CarpoolListing offer = CarpoolListing.builder().id(2L).userId(DRIVER).type(CarpoolListingType.OFFER).build();
        connection = CarpoolConnection.builder()
                .id(CONNECTION_ID)
                .requesterListingId(1L).requesterUserId(PASSENGER)
                .targetListingId(2L).targetUserId(DRIVER)
                .status(CarpoolConnectionStatus.ACCEPTED)
                .respondedAt(LocalDateTime.now().minusDays(1))
                .firstTripAt(LocalDateTime.now().minusHours(1))
                .build();
        lenient().when(connectionRepository.findByIdAndIsDeletedFalse(CONNECTION_ID)).thenReturn(Optional.of(connection));
        lenient().when(listingRepository.findById(1L)).thenReturn(Optional.of(seeker));
        lenient().when(listingRepository.findById(2L)).thenReturn(Optional.of(offer));
        lenient().when(ratingRepository.findByConnectionIdAndRaterUserIdAndIsDeletedFalse(any(), any()))
                .thenReturn(Optional.empty());
        lenient().when(ratingRepository.save(any(CarpoolRating.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static CarpoolRatingRequest stars(Integer n, String comment) {
        return CarpoolRatingRequest.builder().rating(n).comment(comment).build();
    }

    private CarpoolRating savedRating() {
        ArgumentCaptor<CarpoolRating> captor = ArgumentCaptor.forClass(CarpoolRating.class);
        verify(ratingRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void passengerRatesDriver() {
        GenericResponse res = service.rate(CONNECTION_ID, PASSENGER, stars(5, "  Smooth ride  "));

        assertEquals("201", res.getCode());
        CarpoolRating r = savedRating();
        assertEquals(DRIVER, r.getRatedUserId());
        assertEquals(CarpoolRatingRole.DRIVER, r.getRatedRole());
        assertEquals(PASSENGER, r.getRaterUserId());
        assertEquals(2L, r.getListingId());
        assertEquals("Smooth ride", r.getComment());
        verify(notificationService).sendRatingReceivedNotification(r);
    }

    @Test
    void driverRatesPassenger() {
        service.rate(CONNECTION_ID, DRIVER, stars(4, null));

        CarpoolRating r = savedRating();
        assertEquals(PASSENGER, r.getRatedUserId());
        assertEquals(CarpoolRatingRole.PASSENGER, r.getRatedRole());
    }

    @Test
    void strangerCannotRate() {
        GenericResponse res = service.rate(CONNECTION_ID, 99, stars(1, null));

        assertEquals("403", res.getCode());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void unknownConnectionIs404() {
        when(connectionRepository.findByIdAndIsDeletedFalse(77L)).thenReturn(Optional.empty());
        assertEquals("404", service.rate(77L, PASSENGER, stars(3, null)).getCode());
    }

    @Test
    void rejectsStarsOutsideOneToFive() {
        assertEquals("400", service.rate(CONNECTION_ID, PASSENGER, stars(0, null)).getCode());
        assertEquals("400", service.rate(CONNECTION_ID, PASSENGER, stars(6, null)).getCode());
        assertEquals("400", service.rate(CONNECTION_ID, PASSENGER, stars(null, null)).getCode());
        assertEquals("400", service.rate(CONNECTION_ID, PASSENGER, stars(3, "x".repeat(501))).getCode());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void cannotRateBeforeTheFirstTrip() {
        connection.setFirstTripAt(LocalDateTime.now().plusHours(2));

        GenericResponse res = service.rate(CONNECTION_ID, PASSENGER, stars(5, null));

        assertEquals("400", res.getCode());
        assertTrue(res.getMessage().startsWith("You can rate after the first trip on"));
    }

    @Test
    void cannotRatePendingOrRejectedConnections() {
        connection.setStatus(CarpoolConnectionStatus.PENDING);
        assertEquals("400", service.rate(CONNECTION_ID, PASSENGER, stars(5, null)).getCode());
        connection.setStatus(CarpoolConnectionStatus.REJECTED);
        assertEquals("400", service.rate(CONNECTION_ID, PASSENGER, stars(5, null)).getCode());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void cancelledBeforeFirstTripCannotBeRated() {
        connection.setStatus(CarpoolConnectionStatus.CANCELLED);
        connection.setRespondedAt(connection.getFirstTripAt().minusHours(3));

        GenericResponse res = service.rate(CONNECTION_ID, PASSENGER, stars(2, null));

        assertEquals("400", res.getCode());
        assertEquals("You can rate only after sharing a ride", res.getMessage());
    }

    @Test
    void cancelledAfterRidingCanStillBeRated() {
        connection.setStatus(CarpoolConnectionStatus.CANCELLED);
        connection.setRespondedAt(connection.getFirstTripAt().plusDays(10));

        assertEquals("201", service.rate(CONNECTION_ID, PASSENGER, stars(2, null)).getCode());
    }

    @Test
    void legacyAcceptedConnectionWithoutFirstTripIsRateable() {
        connection.setFirstTripAt(null);
        assertEquals("201", service.rate(CONNECTION_ID, PASSENGER, stars(4, null)).getCode());
    }

    @Test
    void secondRatingIsRejected() {
        when(ratingRepository.findByConnectionIdAndRaterUserIdAndIsDeletedFalse(CONNECTION_ID, PASSENGER))
                .thenReturn(Optional.of(new CarpoolRating()));

        GenericResponse res = service.rate(CONNECTION_ID, PASSENGER, stars(5, null));

        assertEquals("400", res.getCode());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    void updateEditsExistingRating() {
        CarpoolRating existing = CarpoolRating.builder().id(3L).connectionId(CONNECTION_ID)
                .raterUserId(PASSENGER).ratedUserId(DRIVER).ratedRole(CarpoolRatingRole.DRIVER)
                .rating(2).comment("Late").build();
        when(ratingRepository.findByConnectionIdAndRaterUserIdAndIsDeletedFalse(CONNECTION_ID, PASSENGER))
                .thenReturn(Optional.of(existing));

        GenericResponse res = service.updateRating(CONNECTION_ID, PASSENGER, stars(4, ""));

        assertEquals("200", res.getCode());
        assertEquals(4, existing.getRating());
        assertNull(existing.getComment());
        verify(notificationService, never()).sendRatingReceivedNotification(any());
    }

    @Test
    void updateWithoutRatingIs404() {
        assertEquals("404", service.updateRating(CONNECTION_ID, PASSENGER, stars(4, null)).getCode());
    }

    @Test
    void statusTellsAppWhetherToShowRateButton() {
        CarpoolRatingStatusResponse open = (CarpoolRatingStatusResponse)
                service.getRatingStatus(CONNECTION_ID, PASSENGER).getBody();
        assertTrue(open.isCanRate());
        assertNull(open.getReason());
        assertEquals(DRIVER, open.getRatedUserId());
        assertEquals(CarpoolRatingRole.DRIVER, open.getRatedRole());
        assertNull(open.getMyRating());

        connection.setFirstTripAt(LocalDateTime.now().plusDays(1));
        CarpoolRatingStatusResponse early = (CarpoolRatingStatusResponse)
                service.getRatingStatus(CONNECTION_ID, DRIVER).getBody();
        assertFalse(early.isCanRate());
        assertNotNull(early.getReason());
        assertEquals(CarpoolRatingRole.PASSENGER, early.getRatedRole());
    }

    @Test
    void statusIncludesMyRating() {
        when(ratingRepository.findByConnectionIdAndRaterUserIdAndIsDeletedFalse(CONNECTION_ID, PASSENGER))
                .thenReturn(Optional.of(CarpoolRating.builder().id(3L).rating(5).build()));

        CarpoolRatingResponse mine = ((CarpoolRatingStatusResponse)
                service.getRatingStatus(CONNECTION_ID, PASSENGER).getBody()).getMyRating();

        assertEquals(5, mine.getRating());
    }
}
