package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.dao.CarRentalListingRepository;
import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.dao.RentalCycleRepository;
import com.autoadda.apis.vehicle.dao.VehicleBorrowingRepository;
import com.autoadda.apis.vehicle.entity.CarRentalListing;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.BorrowingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.RentalCycleStatus;
import com.autoadda.apis.vehicle.enums.RentalListingStatus;
import com.autoadda.apis.vehicle.util.CarpoolRecurrence;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Whether a vehicle is currently "out" with someone other than its owner, and who holds it.
 *
 * <p>A vehicle is out from the moment the owner commits to handing it over: a borrowing that is
 * APPROVED or later, or a rental cycle that is AWAITING_START or ACTIVE. While it is out:
 * <ul>
 *   <li>only the current holder (borrower or renter) may use it in a carpool offer;</li>
 *   <li>the owner can't list it for rent, carpool with it, lend it or rent it out again;</li>
 *   <li>the owner's existing ACTIVE rental and carpool listings for it are PAUSED with a
 *       {@code pausedReason}, and resume automatically once it comes back.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleAvailabilityService {

    public static final List<BorrowingStatus> OUT_BORROWING_STATUSES = List.of(
            BorrowingStatus.APPROVED, BorrowingStatus.ACTIVE,
            BorrowingStatus.TRANSFER_REQUESTED, BorrowingStatus.RETURN_INITIATED);

    public static final List<RentalCycleStatus> OUT_RENTAL_STATUSES = List.of(
            RentalCycleStatus.AWAITING_START, RentalCycleStatus.ACTIVE);

    public static final String LENT_OUT_MESSAGE =
            "This vehicle is currently lent out. It is unavailable until it is returned.";
    public static final String RENTED_OUT_MESSAGE =
            "This vehicle is currently rented out. It is unavailable until it is returned.";

    public enum HoldType { BORROWED, RENTED }

    /** Who has the vehicle right now. */
    public record VehicleHold(HoldType type, Integer holderId, Integer ownerId) {
        public String message() {
            return type == HoldType.BORROWED ? LENT_OUT_MESSAGE : RENTED_OUT_MESSAGE;
        }
    }

    private final VehicleBorrowingRepository borrowingRepository;
    private final RentalCycleRepository cycleRepository;
    private final CarRentalListingRepository rentalListingRepository;
    private final CarpoolListingRepository carpoolListingRepository;

    /** The current hold on the vehicle, if it is lent or rented out. */
    public Optional<VehicleHold> findHold(Integer vehicleId) {
        if (vehicleId == null) {
            return Optional.empty();
        }
        Optional<VehicleHold> borrowed = borrowingRepository
                .findByVehicleIdAndStatusInAndIsDeletedFalse(vehicleId, OUT_BORROWING_STATUSES)
                .map(b -> new VehicleHold(HoldType.BORROWED, b.getBorrowerId(), b.getOwnerId()));
        if (borrowed.isPresent()) {
            return borrowed;
        }
        return cycleRepository.findFirstByVehicleIdAndStatusInAndIsDeletedFalse(vehicleId, OUT_RENTAL_STATUSES)
                .map(c -> new VehicleHold(HoldType.RENTED, c.getRenterId(), c.getOwnerId()));
    }

    /** True when the vehicle is held by someone other than the given owner. */
    public Optional<VehicleHold> findHoldByOtherThan(Integer vehicleId, Integer ownerId) {
        return findHold(vehicleId).filter(h -> !h.holderId().equals(ownerId));
    }

    /**
     * Call after the vehicle has gone out. Pauses the owner's ACTIVE rental and carpool listings
     * for it, recording why. Does nothing if the owner is holding it themselves.
     */
    public void pauseOwnerListings(Integer vehicleId) {
        Optional<VehicleHold> hold = findHold(vehicleId);
        if (hold.isEmpty() || hold.get().holderId().equals(hold.get().ownerId())) {
            return;
        }
        String reason = hold.get().message();

        List<CarRentalListing> rentals = rentalListingRepository
                .findByVehicleIdAndStatusAndIsDeletedFalse(vehicleId, RentalListingStatus.ACTIVE);
        for (CarRentalListing listing : rentals) {
            listing.setStatus(RentalListingStatus.PAUSED);
            listing.setPausedReason(reason);
        }
        rentalListingRepository.saveAll(rentals);

        List<CarpoolListing> carpools = carpoolListingRepository
                .findByVehicleDetails_IdAndUserIdAndStatusAndIsDeletedFalse(
                        vehicleId, hold.get().ownerId(), CarpoolListingStatus.ACTIVE);
        for (CarpoolListing listing : carpools) {
            listing.setStatus(CarpoolListingStatus.PAUSED);
            listing.setPausedReason(reason);
        }
        carpoolListingRepository.saveAll(carpools);

        if (!rentals.isEmpty() || !carpools.isEmpty()) {
            log.info("Vehicle {} is out ({}): paused {} rental and {} carpool listing(s) of owner {}",
                    vehicleId, hold.get().type(), rentals.size(), carpools.size(), hold.get().ownerId());
        }
    }

    /**
     * Call after the vehicle has come back (returned or cancelled). Resumes listings that were
     * paused by {@link #pauseOwnerListings}, unless the vehicle is still out. A carpool listing
     * whose travel time has passed meanwhile moves to its next trip if it repeats, else becomes EXPIRED.
     */
    public void resumeOwnerListings(Integer vehicleId) {
        if (findHold(vehicleId).isPresent()) {
            return;
        }

        List<CarRentalListing> rentals = rentalListingRepository
                .findByVehicleIdAndStatusAndPausedReasonIsNotNullAndIsDeletedFalse(vehicleId, RentalListingStatus.PAUSED);
        boolean hasActiveRental = rentalListingRepository
                .existsByVehicleIdAndStatusAndIsDeletedFalse(vehicleId, RentalListingStatus.ACTIVE);
        for (CarRentalListing listing : rentals) {
            listing.setPausedReason(null);
            // Only one ACTIVE rental listing per vehicle; any extra stays PAUSED for the owner to handle.
            if (!hasActiveRental) {
                listing.setStatus(RentalListingStatus.ACTIVE);
                hasActiveRental = true;
            }
        }
        rentalListingRepository.saveAll(rentals);

        List<CarpoolListing> carpools = carpoolListingRepository
                .findByVehicleDetails_IdAndStatusAndPausedReasonIsNotNullAndIsDeletedFalse(vehicleId, CarpoolListingStatus.PAUSED);
        LocalDateTime now = LocalDateTime.now();
        for (CarpoolListing listing : carpools) {
            listing.setPausedReason(null);
            boolean past = listing.getTravelDateTime() != null && listing.getTravelDateTime().isBefore(now);
            // A repeating listing whose trip passed while paused moves on to its next trip instead of expiring.
            listing.setStatus(!past || CarpoolRecurrence.rollForward(listing, now)
                    ? CarpoolListingStatus.ACTIVE
                    : CarpoolListingStatus.EXPIRED);
        }
        carpoolListingRepository.saveAll(carpools);

        if (!rentals.isEmpty() || !carpools.isEmpty()) {
            log.info("Vehicle {} is back: resumed {} rental and {} carpool listing(s)", vehicleId, rentals.size(), carpools.size());
        }
    }
}
