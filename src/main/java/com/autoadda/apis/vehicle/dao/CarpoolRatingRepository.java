package com.autoadda.apis.vehicle.dao;

import com.autoadda.apis.vehicle.entity.CarpoolRating;
import com.autoadda.apis.vehicle.enums.CarpoolRatingRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CarpoolRatingRepository extends JpaRepository<CarpoolRating, Long> {

    Optional<CarpoolRating> findByConnectionIdAndRaterUserIdAndIsDeletedFalse(Long connectionId, Integer raterUserId);

    /** Average and count of ratings each user received, split by the role they were rated in. */
    @Query("SELECT r.ratedUserId AS ratedUserId, r.ratedRole AS ratedRole, " +
           "AVG(r.rating) AS average, COUNT(r) AS total " +
           "FROM CarpoolRating r WHERE r.ratedUserId IN :userIds AND r.isDeleted = false " +
           "GROUP BY r.ratedUserId, r.ratedRole")
    List<RatingStatsView> findStatsByRatedUserIds(@Param("userIds") Collection<Integer> userIds);

    interface RatingStatsView {
        Integer getRatedUserId();
        CarpoolRatingRole getRatedRole();
        Double getAverage();
        Long getTotal();
    }
}
