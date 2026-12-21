package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.dao.CarpoolConnectionRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.entity.CarpoolConnection;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolConnectionStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.mapper.CarpoolConnectionMapper;
import com.autoadda.apis.vehicle.mapper.CarpoolListingMapper;
import com.autoadda.apis.vehicle.response.CarpoolConnectionResponse;
import com.autoadda.apis.vehicle.response.GenericResponse;
import com.autoadda.apis.vehicle.service.impl.CarpoolConnectionServiceImpl;
import com.autoadda.apis.vehicle.service.impl.CarpoolNotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** GET /carpool-listings/{id}/connections: the owner sees the connections on one listing. */
@ExtendWith(MockitoExtension.class)
class CarpoolListingConnectionsTest {

    @Mock private CarpoolConnectionRepository connectionRepository;
    @Mock private CarpoolListingRepository listingRepository;
    @Mock private CarpoolConnectionMapper connectionMapper;
    @Mock private CarpoolListingMapper listingMapper;
    @Mock private CarpoolNotificationService notificationService;
    @InjectMocks private CarpoolConnectionServiceImpl service;

    private final CarpoolListing offer = CarpoolListing.builder().id(24L).userId(1).type(CarpoolListingType.OFFER).build();

    @BeforeEach
    void listingExists() {
        lenient().when(listingRepository.findByIdAndIsDeletedFalse(24L)).thenReturn(Optional.of(offer));
    }

    private static CarpoolConnection connection(long id, long requesterListing, long targetListing) {
        return CarpoolConnection.builder().id(id)
                .requesterListingId(requesterListing).targetListingId(targetListing)
                .status(CarpoolConnectionStatus.ACCEPTED).build();
    }

    @Test
    @SuppressWarnings("unchecked")
    void ownerGetsAcceptedConnectionsFromEitherSide() {
        // 7: a seeker requested the offer; 8: the offerer invited a seeker.
        CarpoolConnection seekerAsked = connection(7, 50, 24);
        CarpoolConnection offererInvited = connection(8, 24, 60);
        when(connectionRepository.findAllForListingAndStatus(24L, CarpoolConnectionStatus.ACCEPTED))
                .thenReturn(List.of(seekerAsked, offererInvited));
        when(listingRepository.findById(any())).thenReturn(Optional.of(offer));
        CarpoolConnectionResponse r7 = new CarpoolConnectionResponse();
        r7.setId(7L);
        CarpoolConnectionResponse r8 = new CarpoolConnectionResponse();
        r8.setId(8L);
        when(connectionMapper.toResponse(eq(seekerAsked), any(), any())).thenReturn(r7);
        when(connectionMapper.toResponse(eq(offererInvited), any(), any())).thenReturn(r8);

        GenericResponse response = service.getConnectionsForListing(24L, 1, CarpoolConnectionStatus.ACCEPTED);

        assertEquals("200", response.getCode());
        List<CarpoolConnectionResponse> body = (List<CarpoolConnectionResponse>) response.getBody();
        assertEquals(List.of(7L, 8L), body.stream().map(CarpoolConnectionResponse::getId).toList());
        verify(connectionRepository, never()).findAllForListing(any());
    }

    @Test
    void withoutStatusAllConnectionsAreReturned() {
        when(connectionRepository.findAllForListing(24L)).thenReturn(List.of());

        GenericResponse response = service.getConnectionsForListing(24L, 1, null);

        assertEquals("200", response.getCode());
        assertEquals(List.of(), response.getBody());
        verify(connectionRepository, never()).findAllForListingAndStatus(any(), any());
    }

    @Test
    void someoneElseIsRefused() {
        GenericResponse response = service.getConnectionsForListing(24L, 99, null);

        assertEquals("403", response.getCode());
        assertEquals("error", response.getStatus());
        verifyNoInteractions(connectionRepository);
    }

    @Test
    void unknownListingIsNotFound() {
        GenericResponse response = service.getConnectionsForListing(404L, 1, null);

        assertEquals("404", response.getCode());
        verifyNoInteractions(connectionRepository);
    }
}
