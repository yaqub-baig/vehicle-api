package com.autoadda.apis.vehicle.service.impl;

import com.autoadda.apis.vehicle.dao.CarpoolListingRepository;
import com.autoadda.apis.vehicle.dao.VehicleDetailsRepository;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.entity.VehicleDetails;
import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.enums.DriverGender;
import com.autoadda.apis.vehicle.enums.LanguageSpoken;
import com.autoadda.apis.vehicle.mapper.CarpoolListingMapper;
import com.autoadda.apis.vehicle.request.CarpoolListingRequest;
import com.autoadda.apis.vehicle.response.GenericResponse;
import com.autoadda.apis.vehicle.service.CarpoolListingService;
import com.autoadda.apis.vehicle.service.VehicleAvailabilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autoadda.apis.vehicle.util.CountryCodes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CarpoolListingServiceImpl implements CarpoolListingService {

    private static final String ERROR = "error";
    private static final String SUCCESS = "success";
    private static final String LISTING_NOT_FOUND = "Carpool listing not found";
    private static final String LISTINGS_RETRIEVED_SUCCESSFULLY = "Listings retrieved successfully";

    private final CarpoolListingRepository listingRepository;
    private final CarpoolListingMapper listingMapper;
    private final VehicleDetailsRepository vehicleDetailsRepository;
    private final VehicleAvailabilityService availabilityService;

    @Override
    @Transactional
    public GenericResponse createListing(CarpoolListingRequest request, Integer userId) {
        log.info("Creating carpool listing type {} for user {}", request.getType(), userId);

        GenericResponse validationError = validateListingRequest(request);
        if (validationError != null) {
            return validationError;
        }

        GenericResponse vehicleError = validateVehicleUse(request.getVehicleDetailsId(), userId);
        if (vehicleError != null) {
            return vehicleError;
        }

        CarpoolListing listing = listingMapper.toEntity(request, userId);
        CarpoolListing savedListing = listingRepository.save(listing);

        log.info("Carpool listing created with ID: {}", savedListing.getId());

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("201")
                .message("Carpool listing created successfully")
                .body(listingMapper.toResponse(savedListing))
                .build();
    }

    @Override
    @Transactional
    public GenericResponse updateListing(Long listingId, CarpoolListingRequest request, Integer userId) {
        log.info("Updating carpool listing {} by user {}", listingId, userId);

        Optional<CarpoolListing> listingOpt = listingRepository.findByIdAndIsDeletedFalse(listingId);
        if (listingOpt.isEmpty()) {
            return GenericResponse.builder().status(ERROR).code("404").message(LISTING_NOT_FOUND).build();
        }

        CarpoolListing listing = listingOpt.get();

        if (!listing.getUserId().equals(userId)) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("403")
                    .message("You are not authorized to edit this listing")
                    .build();
        }

        if (listing.getStatus() != CarpoolListingStatus.ACTIVE) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("400")
                    .message("Only active listings can be edited")
                    .build();
        }

        GenericResponse validationError = validateListingRequest(request);
        if (validationError != null) {
            return validationError;
        }

        GenericResponse vehicleError = validateVehicleUse(request.getVehicleDetailsId(), userId);
        if (vehicleError != null) {
            return vehicleError;
        }

        listingMapper.applyUpdate(listing, request);
        CarpoolListing savedListing = listingRepository.save(listing);

        log.info("Carpool listing {} updated by user {}", listingId, userId);

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message("Carpool listing updated successfully")
                .body(listingMapper.toResponse(savedListing))
                .build();
    }

    @Override
    @Transactional
    public GenericResponse cancelListing(Long listingId, Integer userId) {
        return closeListing(listingId, userId, CarpoolListingStatus.CANCELLED, "cancelled");
    }

    @Override
    @Transactional
    public GenericResponse completeListing(Long listingId, Integer userId) {
        return closeListing(listingId, userId, CarpoolListingStatus.COMPLETED, "marked as completed");
    }

    private GenericResponse closeListing(Long listingId, Integer userId, CarpoolListingStatus newStatus,
                                          String actionDescription) {
        Optional<CarpoolListing> listingOpt = listingRepository.findByIdAndIsDeletedFalse(listingId);
        if (listingOpt.isEmpty()) {
            return GenericResponse.builder().status(ERROR).code("404").message(LISTING_NOT_FOUND).build();
        }

        CarpoolListing listing = listingOpt.get();

        if (!listing.getUserId().equals(userId)) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("403")
                    .message("You are not authorized to update this listing")
                    .build();
        }

        boolean cancellingPaused = newStatus == CarpoolListingStatus.CANCELLED
                && listing.getStatus() == CarpoolListingStatus.PAUSED;
        if (listing.getStatus() != CarpoolListingStatus.ACTIVE && !cancellingPaused) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("400")
                    .message("Only active listings can be " + actionDescription)
                    .build();
        }

        listing.setStatus(newStatus);
        listing.setPausedReason(null);
        CarpoolListing savedListing = listingRepository.save(listing);

        log.info("Carpool listing {} {} by user {}", listingId, actionDescription, userId);

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message("Carpool listing " + actionDescription)
                .body(listingMapper.toResponse(savedListing))
                .build();
    }

    @Override
    public GenericResponse getListingById(Long listingId) {
        Optional<CarpoolListing> listingOpt = listingRepository.findByIdAndIsDeletedFalse(listingId);
        if (listingOpt.isEmpty()) {
            return GenericResponse.builder().status(ERROR).code("404").message(LISTING_NOT_FOUND).build();
        }

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message("Listing retrieved successfully")
                .body(listingMapper.toResponse(listingOpt.get()))
                .build();
    }

    @Override
    public GenericResponse getMyListings(Integer userId, CarpoolListingType typeFilter) {
        List<CarpoolListing> listings = typeFilter != null
                ? listingRepository.findByUserIdAndTypeAndDiscoverableTrueAndIsDeletedFalseOrderByCreatedAtDesc(userId, typeFilter)
                : listingRepository.findByUserIdAndDiscoverableTrueAndIsDeletedFalseOrderByCreatedAtDesc(userId);

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message(LISTINGS_RETRIEVED_SUCCESSFULLY)
                .body(listingMapper.toResponseList(listings))
                .build();
    }

    @Override
    public GenericResponse getMatchesForListing(Long listingId, Integer userId) {
        Optional<CarpoolListing> listingOpt = listingRepository.findByIdAndIsDeletedFalse(listingId);
        if (listingOpt.isEmpty()) {
            return GenericResponse.builder().status(ERROR).code("404").message(LISTING_NOT_FOUND).build();
        }

        CarpoolListing listing = listingOpt.get();

        if (!listing.getUserId().equals(userId)) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("403")
                    .message("You can only view matches for your own listing")
                    .build();
        }

        if (listing.getStatus() != CarpoolListingStatus.ACTIVE) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("400")
                    .message("This listing is not active")
                    .build();
        }

        Long originTerritoryAreaId = listing.getOriginAddress().getTerritoryArea().getId();
        Long destinationTerritoryAreaId = listing.getDestinationAddress().getTerritoryArea().getId();

        List<CarpoolListing> matches;
        if (listing.getType() == CarpoolListingType.SEEKER) {
            DriverGender requiredGender = null;
            if (listing.getDriverGenderPreference() != null) {
                switch (listing.getDriverGenderPreference()) {
                    case FEMALE_ONLY -> requiredGender = DriverGender.FEMALE;
                    case MALE_ONLY -> requiredGender = DriverGender.MALE;
                    default -> requiredGender = null;
                }
            }
            matches = listingRepository.findMatchingOffersForSeeker(
                    originTerritoryAreaId, destinationTerritoryAreaId,
                    userId, listing.getBudget(), LocalDateTime.now(),
                    listing.getTripDirection(), requiredGender);
        } else {
            matches = listingRepository.findMatchingSeekersForOffer(
                    originTerritoryAreaId, destinationTerritoryAreaId,
                    userId, listing.getBudget(), LocalDateTime.now(),
                    listing.getTripDirection());
        }

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message("Matches retrieved successfully")
                .body(listingMapper.toResponseList(matches))
                .build();
    }

    @Override
    public GenericResponse browseListings(CarpoolListingType type, Long originTerritoryAreaId,
                                           Long destinationTerritoryAreaId, CarpoolFrequency frequency,
                                           CarpoolTripDirection tripDirection, DriverGender driverGender,
                                           String nationality, LanguageSpoken language) {
        List<CarpoolListing> listings = listingRepository
                .browseListings(type, originTerritoryAreaId, destinationTerritoryAreaId,
                        frequency, tripDirection, driverGender, CountryCodes.normalizeOptional(nationality), language,
                        CarpoolListingStatus.ACTIVE);

        return GenericResponse.builder()
                .status(SUCCESS)
                .code("200")
                .message(LISTINGS_RETRIEVED_SUCCESSFULLY)
                .body(listingMapper.toResponseList(listings))
                .build();
    }

    /**
     * A vehicle on a carpool listing must be usable by the poster right now: while it is lent or
     * rented out only the current borrower/renter may use it; otherwise only its owner.
     */
    private GenericResponse validateVehicleUse(Integer vehicleId, Integer userId) {
        if (vehicleId == null) {
            return null;
        }
        Optional<VehicleDetails> vehicle = vehicleDetailsRepository.findById(vehicleId);
        if (vehicle.isEmpty()) {
            return GenericResponse.builder().status(ERROR).code("404").message("Vehicle not found").build();
        }
        Optional<VehicleAvailabilityService.VehicleHold> hold =
                availabilityService.findHoldByOtherThan(vehicleId, vehicle.get().getCustomerId());
        if (hold.isPresent()) {
            return hold.get().holderId().equals(userId)
                    ? null
                    : GenericResponse.builder().status(ERROR).code("400").message(hold.get().message()).build();
        }
        if (!userId.equals(vehicle.get().getCustomerId())) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("403")
                    .message("You can only offer a carpool with your own vehicle, or one you are currently borrowing or renting")
                    .build();
        }
        return null;
    }

    private GenericResponse validateListingRequest(CarpoolListingRequest request) {
        if (request.getTravelDateTime().isBefore(LocalDateTime.now())) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("400")
                    .message("Travel date/time must be in the future")
                    .build();
        }

        if (request.getRecurrenceEndDate() != null
                && request.getRecurrenceEndDate().isBefore(request.getTravelDateTime().toLocalDate())) {
            return GenericResponse.builder()
                    .status(ERROR)
                    .code("400")
                    .message("Recurrence end date can't be before the first trip date")
                    .build();
        }

        if (request.getType() == CarpoolListingType.OFFER) {
            if (request.getAvailableSeats() == null || request.getAvailableSeats() <= 0) {
                return GenericResponse.builder()
                        .status(ERROR)
                        .code("400")
                        .message("Available seats are required for an offer listing")
                        .build();
            }
        } else {
            // SEEKER listings never carry offer-only fields, even if the client sent them.
            request.setAvailableSeats(null);
            request.setCarDescription(null);
            request.setDriverGender(null);
        }

        if (request.getType() == CarpoolListingType.OFFER) {
            // OFFER listings never carry seeker-only fields.
            request.setDriverGenderPreference(null);
        }

        return null;
    }
}
