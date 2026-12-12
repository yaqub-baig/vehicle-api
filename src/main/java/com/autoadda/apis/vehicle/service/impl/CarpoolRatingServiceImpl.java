package com.autoadda.apis.vehicle.service.impl;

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
import com.autoadda.apis.vehicle.service.CarpoolRatingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * Ratings between the two people on a carpool connection: the passenger rates the driver and the
 * driver rates the passenger. One rating per person per connection, which they can edit, given once
 * the first trip after acceptance has happened. That also covers DAILY/WEEKLY/MONTHLY rides, which
 * keep one connection across all their trips.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CarpoolRatingServiceImpl implements CarpoolRatingService {

    private static final String ERROR = "error";
    private static final String SUCCESS = "success";
    static final String CONNECTION_NOT_FOUND = "Carpool connection request not found";
    static final String NOT_A_PARTY = "Only people on this ride can rate it";
    static final String NOT_SHARED = "You can rate only after sharing a ride";
    static final String ALREADY_RATED = "You already rated this ride — edit your rating instead";
    static final String NOT_RATED_YET = "You haven't rated this ride yet";
    static final String INVALID_STARS = "Rating must be a whole number from 1 to 5";
    static final String COMMENT_TOO_LONG = "Comment can be at most 500 characters";
    private static final int MAX_COMMENT = 500;
    private static final DateTimeFormatter TRIP_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private final CarpoolConnectionRepository connectionRepository;
    private final CarpoolListingRepository listingRepository;
    private final CarpoolRatingRepository ratingRepository;
    private final CarpoolNotificationService notificationService;

    /** The connection as seen by one of its two people. */
    private record Ride(Integer ratedUserId, CarpoolRatingRole ratedRole, Long offerListingId) {}

    @Override
    @Transactional
    public GenericResponse rate(Long connectionId, Integer userId, CarpoolRatingRequest request) {
        GenericResponse invalid = validate(request);
        if (invalid != null) {
            return invalid;
        }
        Optional<CarpoolConnection> connectionOpt = connectionRepository.findByIdAndIsDeletedFalse(connectionId);
        if (connectionOpt.isEmpty()) {
            return error("404", CONNECTION_NOT_FOUND);
        }
        CarpoolConnection connection = connectionOpt.get();
        if (!isParty(connection, userId)) {
            return error("403", NOT_A_PARTY);
        }
        String notYet = whyNotRateable(connection, LocalDateTime.now());
        if (notYet != null) {
            return error("400", notYet);
        }
        if (ratingRepository.findByConnectionIdAndRaterUserIdAndIsDeletedFalse(connectionId, userId).isPresent()) {
            return error("400", ALREADY_RATED);
        }

        Ride ride = resolveRide(connection, userId);
        CarpoolRating saved = ratingRepository.save(CarpoolRating.builder()
                .connectionId(connectionId)
                .listingId(ride.offerListingId())
                .raterUserId(userId)
                .ratedUserId(ride.ratedUserId())
                .ratedRole(ride.ratedRole())
                .rating(request.getRating())
                .comment(trimToNull(request.getComment()))
                .build());

        log.info("User {} rated user {} as {} with {} star(s) on carpool connection {}",
                userId, ride.ratedUserId(), ride.ratedRole(), saved.getRating(), connectionId);
        notificationService.sendRatingReceivedNotification(saved);

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("201")
                .message("Thanks for rating your ride")
                .body(toResponse(saved))
                .build();
    }

    @Override
    @Transactional
    public GenericResponse updateRating(Long connectionId, Integer userId, CarpoolRatingRequest request) {
        GenericResponse invalid = validate(request);
        if (invalid != null) {
            return invalid;
        }
        Optional<CarpoolConnection> connectionOpt = connectionRepository.findByIdAndIsDeletedFalse(connectionId);
        if (connectionOpt.isEmpty()) {
            return error("404", CONNECTION_NOT_FOUND);
        }
        if (!isParty(connectionOpt.get(), userId)) {
            return error("403", NOT_A_PARTY);
        }
        Optional<CarpoolRating> existing =
                ratingRepository.findByConnectionIdAndRaterUserIdAndIsDeletedFalse(connectionId, userId);
        if (existing.isEmpty()) {
            return error("404", NOT_RATED_YET);
        }

        CarpoolRating rating = existing.get();
        rating.setRating(request.getRating());
        rating.setComment(trimToNull(request.getComment()));
        CarpoolRating saved = ratingRepository.save(rating);

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message("Rating updated")
                .body(toResponse(saved))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public GenericResponse getRatingStatus(Long connectionId, Integer userId) {
        Optional<CarpoolConnection> connectionOpt = connectionRepository.findByIdAndIsDeletedFalse(connectionId);
        if (connectionOpt.isEmpty()) {
            return error("404", CONNECTION_NOT_FOUND);
        }
        CarpoolConnection connection = connectionOpt.get();
        if (!isParty(connection, userId)) {
            return error("403", NOT_A_PARTY);
        }

        Ride ride = resolveRide(connection, userId);
        String reason = whyNotRateable(connection, LocalDateTime.now());
        CarpoolRatingResponse myRating = ratingRepository
                .findByConnectionIdAndRaterUserIdAndIsDeletedFalse(connectionId, userId)
                .map(this::toResponse)
                .orElse(null);

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message("Rating status retrieved")
                .body(CarpoolRatingStatusResponse.builder()
                        .connectionId(connectionId)
                        .canRate(reason == null)
                        .reason(reason)
                        .ratedUserId(ride.ratedUserId())
                        .ratedRole(ride.ratedRole())
                        .myRating(myRating)
                        .build())
                .build();
    }

    /**
     * Null when a ride has happened on this connection, else the reason it can't be rated yet.
     * ACCEPTED connections qualify once their first trip has passed. A CANCELLED one qualifies only if
     * it was cancelled after its first trip (cancelling overwrites respondedAt with the cancel time).
     * Connections accepted before firstTripAt was recorded have no first trip on file and qualify.
     */
    static String whyNotRateable(CarpoolConnection connection, LocalDateTime now) {
        LocalDateTime firstTrip = connection.getFirstTripAt();
        CarpoolConnectionStatus status = connection.getStatus();

        boolean shared = status == CarpoolConnectionStatus.ACCEPTED
                || (status == CarpoolConnectionStatus.CANCELLED
                    && firstTrip != null
                    && connection.getRespondedAt() != null
                    && connection.getRespondedAt().isAfter(firstTrip));
        if (!shared) {
            return NOT_SHARED;
        }
        if (firstTrip != null && !now.isAfter(firstTrip)) {
            return "You can rate after the first trip on " + firstTrip.format(TRIP_FORMAT);
        }
        return null;
    }

    private Ride resolveRide(CarpoolConnection connection, Integer userId) {
        boolean callerIsRequester = connection.getRequesterUserId().equals(userId);
        Integer otherUserId = callerIsRequester ? connection.getTargetUserId() : connection.getRequesterUserId();

        // The OFFER owner drives. Connections always join one OFFER and one SEEKER listing.
        CarpoolListing requesterListing = listingRepository.findById(connection.getRequesterListingId()).orElse(null);
        CarpoolListing offer = requesterListing != null && requesterListing.getType() == CarpoolListingType.OFFER
                ? requesterListing
                : listingRepository.findById(connection.getTargetListingId()).orElse(null);
        Integer driverId = offer != null ? offer.getUserId() : null;

        CarpoolRatingRole role = otherUserId.equals(driverId) ? CarpoolRatingRole.DRIVER : CarpoolRatingRole.PASSENGER;
        return new Ride(otherUserId, role, offer != null ? offer.getId() : null);
    }

    private static boolean isParty(CarpoolConnection connection, Integer userId) {
        return userId != null
                && (userId.equals(connection.getRequesterUserId()) || userId.equals(connection.getTargetUserId()));
    }

    private static GenericResponse validate(CarpoolRatingRequest request) {
        if (request == null || request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            return error("400", INVALID_STARS);
        }
        if (request.getComment() != null && request.getComment().trim().length() > MAX_COMMENT) {
            return error("400", COMMENT_TOO_LONG);
        }
        return null;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static GenericResponse error(String code, String message) {
        return GenericResponse.builder().status(ERROR).code(code).message(message).build();
    }

    private CarpoolRatingResponse toResponse(CarpoolRating r) {
        return CarpoolRatingResponse.builder()
                .id(r.getId())
                .connectionId(r.getConnectionId())
                .listingId(r.getListingId())
                .raterUserId(r.getRaterUserId())
                .ratedUserId(r.getRatedUserId())
                .ratedRole(r.getRatedRole())
                .rating(r.getRating())
                .comment(r.getComment())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }
}
