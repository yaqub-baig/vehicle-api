package com.autoadda.apis.vehicle.scheduler;

import com.autoadda.apis.vehicle.dao.CarpoolConnectionRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.entity.CarpoolConnection;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolConnectionStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService;
import com.autoadda.apis.vehicle.util.CarpoolRecurrence;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class CarpoolListingExpiryScheduler {

    private final CarpoolListingRepository listingRepository;
    private final CarpoolConnectionRepository connectionRepository;
    private final VehicleAvailabilityService availabilityService;

    @Scheduled(fixedRateString = "${vehicle.carpool.expiry.interval-ms:1800000}")
    public void expireStaleListingsAndConnections() {
        LocalDateTime now = LocalDateTime.now();
        List<CarpoolListing> staleListings = listingRepository
                .findByStatusAndTravelDateTimeBeforeAndIsDeletedFalse(CarpoolListingStatus.ACTIVE, now);

        log.info("Carpool expiry sweep: {} listing(s) past travel time", staleListings.size());

        int rolled = 0;
        for (CarpoolListing listing : staleListings) {
            try {
                // DAILY / WEEKLY / MONTHLY listings move on to their next trip and stay ACTIVE;
                // ONE_TIME listings, and repeating ones past their end date, expire.
                if (CarpoolRecurrence.rollForward(listing, now)) {
                    rolled++;
                } else {
                    listing.setStatus(CarpoolListingStatus.EXPIRED);
                }
                listingRepository.save(listing);
            } catch (Exception e) {
                log.error("Failed to expire/roll carpool listing {}: {}", listing.getId(), e.getMessage(), e);
            }
        }

        // Fully booked repeating rides stay COMPLETED (seats are standing bookings) but still move to the next trip.
        List<CarpoolListing> fullRecurring = listingRepository.findFullRecurringListingsDue(now, now.toLocalDate());
        for (CarpoolListing listing : fullRecurring) {
            try {
                if (CarpoolRecurrence.rollForward(listing, now)) {
                    listingRepository.save(listing);
                    rolled++;
                }
            } catch (Exception e) {
                log.error("Failed to roll carpool listing {}: {}", listing.getId(), e.getMessage(), e);
            }
        }
        // Repeating listings expired before roll-forward existed come back on their next trip.
        int revived = 0;
        for (CarpoolListing listing : listingRepository.findExpiredRecurringListingsToRevive(now.toLocalDate())) {
            try {
                if (reviveExpiredRecurring(listing, now)) {
                    listingRepository.save(listing);
                    revived++;
                }
            } catch (Exception e) {
                log.error("Failed to revive carpool listing {}: {}", listing.getId(), e.getMessage(), e);
            }
        }
        if (revived > 0) {
            log.info("Carpool expiry sweep: revived {} expired repeating listing(s)", revived);
        }

        if (rolled > 0) {
            log.info("Carpool expiry sweep: rolled {} repeating listing(s) forward to their next trip", rolled);
        }

        List<CarpoolConnection> pendingConnections =
                connectionRepository.findByStatusAndIsDeletedFalse(CarpoolConnectionStatus.PENDING);

        for (CarpoolConnection connection : pendingConnections) {
            try {
                boolean requesterInactive = listingRepository.findById(connection.getRequesterListingId())
                        .map(l -> l.getStatus() != CarpoolListingStatus.ACTIVE)
                        .orElse(true);
                boolean targetInactive = listingRepository.findById(connection.getTargetListingId())
                        .map(l -> l.getStatus() != CarpoolListingStatus.ACTIVE)
                        .orElse(true);

                if (requesterInactive || targetInactive) {
                    connection.setStatus(CarpoolConnectionStatus.EXPIRED);
                    connectionRepository.save(connection);
                }
            } catch (Exception e) {
                log.error("Failed to expire carpool connection {}: {}", connection.getId(), e.getMessage(), e);
            }
        }
    }

    /**
     * Moves an EXPIRED repeating listing to its next trip. It becomes ACTIVE (COMPLETED if it has no
     * seats left), or PAUSED when its vehicle is currently lent or rented to someone else.
     */
    private boolean reviveExpiredRecurring(CarpoolListing listing, LocalDateTime now) {
        boolean moved = listing.getTravelDateTime().isBefore(now)
                ? CarpoolRecurrence.rollForward(listing, now)
                : true;
        if (!moved) {
            return false;
        }
        Integer vehicleId = listing.getVehicleDetails() != null ? listing.getVehicleDetails().getId() : null;
        var hold = availabilityService.findHoldByOtherThan(vehicleId, listing.getUserId());
        if (hold.isPresent()) {
            listing.setStatus(CarpoolListingStatus.PAUSED);
            listing.setPausedReason(hold.get().message());
        } else {
            Integer seats = listing.getAvailableSeats();
            listing.setStatus(seats != null && seats <= 0 ? CarpoolListingStatus.COMPLETED : CarpoolListingStatus.ACTIVE);
        }
        return true;
    }
}
