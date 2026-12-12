package com.autoadda.apis.vehicle.dao;

import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.enums.DriverGender;
import com.autoadda.apis.vehicle.enums.LanguageSpoken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CarpoolListingRepository extends JpaRepository<CarpoolListing, Long> {

    List<CarpoolListing> findByVehicleDetails_IdAndUserIdAndStatusAndIsDeletedFalse(
            Integer vehicleId, Integer userId, CarpoolListingStatus status);

    List<CarpoolListing> findByVehicleDetails_IdAndStatusAndPausedReasonIsNotNullAndIsDeletedFalse(
            Integer vehicleId, CarpoolListingStatus status);

    Optional<CarpoolListing> findByIdAndIsDeletedFalse(Long id);

    List<CarpoolListing> findByUserIdAndDiscoverableTrueAndIsDeletedFalseOrderByCreatedAtDesc(Integer userId);

    List<CarpoolListing> findByUserIdAndTypeAndDiscoverableTrueAndIsDeletedFalseOrderByCreatedAtDesc(
            Integer userId, CarpoolListingType type);

    List<CarpoolListing> findByStatusAndTravelDateTimeBeforeAndIsDeletedFalse(
            CarpoolListingStatus status, LocalDateTime cutoff);

    /** Fully booked (auto-COMPLETED) repeating listings whose current trip has passed and that may still repeat. */
    @Query("SELECT l FROM CarpoolListing l WHERE l.status = 'COMPLETED' AND l.isDeleted = false " +
           "AND l.frequency <> 'ONE_TIME' AND l.availableSeats = 0 AND l.travelDateTime < :now " +
           "AND (l.recurrenceEndDate IS NULL OR l.recurrenceEndDate >= :today)")
    List<CarpoolListing> findFullRecurringListingsDue(@Param("now") LocalDateTime now,
                                                      @Param("today") java.time.LocalDate today);

    /**
     * Repeating listings left EXPIRED although their series has not ended — expired by the sweep
     * before roll-forward existed. Nothing expires such a listing any more, so these can be revived.
     */
    @Query("SELECT l FROM CarpoolListing l WHERE l.status = 'EXPIRED' AND l.isDeleted = false " +
           "AND l.frequency <> 'ONE_TIME' AND l.travelDateTime IS NOT NULL " +
           "AND (l.recurrenceEndDate IS NULL OR l.recurrenceEndDate >= :today)")
    List<CarpoolListing> findExpiredRecurringListingsToRevive(@Param("today") java.time.LocalDate today);

    @Query("SELECT l FROM CarpoolListing l WHERE l.type = :type AND l.status = :status AND l.isDeleted = false " +
           "AND l.discoverable = true " +
           "ORDER BY " +
           "CASE WHEN :originTerritoryAreaId IS NULL THEN 0 WHEN l.originAddress.territoryArea.id = :originTerritoryAreaId THEN 0 ELSE 1 END ASC, " +
           "CASE WHEN :destinationTerritoryAreaId IS NULL THEN 0 WHEN l.destinationAddress.territoryArea.id = :destinationTerritoryAreaId THEN 0 ELSE 1 END ASC, " +
           "CASE WHEN :frequency IS NULL THEN 0 WHEN l.frequency = :frequency THEN 0 ELSE 1 END ASC, " +
           "CASE WHEN :tripDirection IS NULL THEN 0 WHEN l.tripDirection = :tripDirection THEN 0 ELSE 1 END ASC, " +
           "CASE WHEN :driverGender IS NULL THEN 0 WHEN l.driverGender = :driverGender THEN 0 ELSE 1 END ASC, " +
           "CASE WHEN :language IS NULL THEN 0 WHEN :language MEMBER OF l.languagesSpoken THEN 0 ELSE 1 END ASC, " +
           "CASE WHEN :nationality IS NULL THEN 0 WHEN l.nationality = :nationality THEN 0 ELSE 1 END ASC, " +
           "l.travelDateTime ASC")
    List<CarpoolListing> browseListings(@Param("type") CarpoolListingType type,
                                         @Param("originTerritoryAreaId") Long originTerritoryAreaId,
                                         @Param("destinationTerritoryAreaId") Long destinationTerritoryAreaId,
                                         @Param("frequency") CarpoolFrequency frequency,
                                         @Param("tripDirection") CarpoolTripDirection tripDirection,
                                         @Param("driverGender") DriverGender driverGender,
                                         @Param("nationality") String nationality,
                                         @Param("language") LanguageSpoken language,
                                         @Param("status") CarpoolListingStatus status);

    @Query("SELECT l FROM CarpoolListing l WHERE l.type = 'OFFER' AND l.status = 'ACTIVE' AND l.isDeleted = false " +
           "AND l.discoverable = true AND l.availableSeats > 0 " +
           "AND l.originAddress.territoryArea.id = :originTerritoryAreaId " +
           "AND l.destinationAddress.territoryArea.id = :destinationTerritoryAreaId " +
           "AND l.userId <> :excludeUserId AND l.budget <= :seekerBudget AND l.travelDateTime >= :now " +
           "AND l.tripDirection = :tripDirection " +
           "AND (:driverGender IS NULL OR l.driverGender = :driverGender) " +
           "ORDER BY l.travelDateTime ASC")
    List<CarpoolListing> findMatchingOffersForSeeker(@Param("originTerritoryAreaId") Long originTerritoryAreaId,
                                                       @Param("destinationTerritoryAreaId") Long destinationTerritoryAreaId,
                                                       @Param("excludeUserId") Integer excludeUserId,
                                                       @Param("seekerBudget") BigDecimal seekerBudget,
                                                       @Param("now") LocalDateTime now,
                                                       @Param("tripDirection") CarpoolTripDirection tripDirection,
                                                       @Param("driverGender") DriverGender driverGender);

    @Query("SELECT l FROM CarpoolListing l WHERE l.type = 'SEEKER' AND l.status = 'ACTIVE' AND l.isDeleted = false " +
           "AND l.discoverable = true " +
           "AND l.originAddress.territoryArea.id = :originTerritoryAreaId " +
           "AND l.destinationAddress.territoryArea.id = :destinationTerritoryAreaId " +
           "AND l.userId <> :excludeUserId AND l.budget >= :offerPricePerSeat AND l.travelDateTime >= :now " +
           "AND l.tripDirection = :tripDirection " +
           "ORDER BY l.travelDateTime ASC")
    List<CarpoolListing> findMatchingSeekersForOffer(@Param("originTerritoryAreaId") Long originTerritoryAreaId,
                                                       @Param("destinationTerritoryAreaId") Long destinationTerritoryAreaId,
                                                       @Param("excludeUserId") Integer excludeUserId,
                                                       @Param("offerPricePerSeat") BigDecimal offerPricePerSeat,
                                                       @Param("now") LocalDateTime now,
                                                       @Param("tripDirection") CarpoolTripDirection tripDirection);
}
