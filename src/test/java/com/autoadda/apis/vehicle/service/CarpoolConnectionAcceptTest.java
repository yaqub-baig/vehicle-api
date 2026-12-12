package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.dao.CarpoolConnectionRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.entity.CarpoolConnection;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolConnectionStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.mapper.CarpoolConnectionMapper;
import com.autoadda.apis.vehicle.mapper.CarpoolListingMapper;
import com.autoadda.apis.vehicle.service.impl.CarpoolConnectionServiceImpl;
import com.autoadda.apis.vehicle.service.impl.CarpoolNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Accepting a connection records the offer's next trip, which is when ratings open. */
@ExtendWith(MockitoExtension.class)
class CarpoolConnectionAcceptTest {

    @Mock private CarpoolConnectionRepository connectionRepository;
    @Mock private CarpoolListingRepository listingRepository;
    @Mock private CarpoolConnectionMapper connectionMapper;
    @Mock private CarpoolListingMapper listingMapper;
    @Mock private CarpoolNotificationService notificationService;
    @InjectMocks private CarpoolConnectionServiceImpl service;

    @Test
    void acceptRecordsFirstTrip() {
        LocalDateTime nextTrip = LocalDateTime.now().plusDays(1).withNano(0);
        CarpoolListing seeker = CarpoolListing.builder().id(1L).userId(20).type(CarpoolListingType.SEEKER).build();
        CarpoolListing offer = CarpoolListing.builder().id(2L).userId(10).type(CarpoolListingType.OFFER)
                .travelDateTime(nextTrip).availableSeats(3).build();
        CarpoolConnection connection = CarpoolConnection.builder().id(5L)
                .requesterListingId(1L).requesterUserId(20)
                .targetListingId(2L).targetUserId(10)
                .status(CarpoolConnectionStatus.PENDING).seatsRequested(1).build();
        when(connectionRepository.findByIdAndIsDeletedFalse(5L)).thenReturn(Optional.of(connection));
        when(listingRepository.findById(1L)).thenReturn(Optional.of(seeker));
        when(listingRepository.findById(2L)).thenReturn(Optional.of(offer));
        when(connectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("200", service.acceptConnection(5L, 10).getCode());

        assertEquals(CarpoolConnectionStatus.ACCEPTED, connection.getStatus());
        assertEquals(nextTrip, connection.getFirstTripAt());
        assertEquals(2, offer.getAvailableSeats());
    }
}
