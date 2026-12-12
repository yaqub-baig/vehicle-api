package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.clients.AuthClient;
import com.autoadda.apis.vehicle.dao.CarpoolRatingRepository;
import com.autoadda.apis.vehicle.dao.CarpoolRatingRepository.RatingStatsView;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolRatingRole;
import com.autoadda.apis.vehicle.response.CarpoolListingResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Listing cards carry the poster's rating in the role the listing puts them in. */
@ExtendWith(MockitoExtension.class)
class CarpoolListingMapperRatingTest {

    @Mock private AuthClient authClient;
    @Mock private CarpoolRatingRepository ratingRepository;
    @Mock private MediaFileMapper mediaFileMapper;
    @InjectMocks private CarpoolListingMapper mapper;

    private static RatingStatsView stats(int userId, CarpoolRatingRole role, double avg, long count) {
        return new RatingStatsView() {
            public Integer getRatedUserId() { return userId; }
            public CarpoolRatingRole getRatedRole() { return role; }
            public Double getAverage() { return avg; }
            public Long getTotal() { return count; }
        };
    }

    private static CarpoolListing listing(long id, int userId, CarpoolListingType type) {
        return CarpoolListing.builder().id(id).userId(userId).type(type).build();
    }

    @Test
    void offerCardsShowDriverRatingAndSeekerCardsShowPassengerRating() {
        // User 4 drives well but is a so-so passenger; user 8 has no ratings.
        when(ratingRepository.findStatsByRatedUserIds(any())).thenReturn(List.of(
                stats(4, CarpoolRatingRole.DRIVER, 4.666, 3),
                stats(4, CarpoolRatingRole.PASSENGER, 3.0, 1)));

        List<CarpoolListingResponse> cards = mapper.toResponseList(List.of(
                listing(1, 4, CarpoolListingType.OFFER),
                listing(2, 4, CarpoolListingType.SEEKER),
                listing(3, 8, CarpoolListingType.OFFER)));

        assertEquals(4.7, cards.get(0).getPosterRating());
        assertEquals(3L, cards.get(0).getPosterRatingCount());
        assertEquals(3.0, cards.get(1).getPosterRating());
        assertEquals(1L, cards.get(1).getPosterRatingCount());
        assertNull(cards.get(2).getPosterRating());
        assertEquals(0L, cards.get(2).getPosterRatingCount());

        // One query for the whole list, not one per card.
        verify(ratingRepository, times(1)).findStatsByRatedUserIds(Set.of(4, 8));
    }

    @Test
    void singleListingLooksUpItsPoster() {
        when(ratingRepository.findStatsByRatedUserIds(Set.of(4)))
                .thenReturn(List.of(stats(4, CarpoolRatingRole.DRIVER, 5.0, 2)));

        CarpoolListingResponse card = mapper.toResponse(listing(1, 4, CarpoolListingType.OFFER));

        assertEquals(5.0, card.getPosterRating());
        assertEquals(2L, card.getPosterRatingCount());
    }

    @Test
    void ratingLookupFailureStillReturnsListing() {
        when(ratingRepository.findStatsByRatedUserIds(any())).thenThrow(new RuntimeException("db down"));

        CarpoolListingResponse card = mapper.toResponse(listing(1, 4, CarpoolListingType.OFFER));

        assertEquals(1L, card.getId());
        assertNull(card.getPosterRating());
        assertEquals(0L, card.getPosterRatingCount());
    }
}
