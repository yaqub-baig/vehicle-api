package com.autoadda.apis.vehicle.entity;

import com.autoadda.apis.vehicle.enums.CarpoolRatingRole;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One person's rating of the other party on a carpool connection. At most one per connection per rater. */
@Entity
@Table(name = "carpool_rating",
        uniqueConstraints = @UniqueConstraint(name = "uk_carpool_rating_connection_rater",
                columnNames = {"connection_id", "rater_user_id"}),
        indexes = @Index(name = "idx_carpool_rating_rated_user", columnList = "rated_user_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CarpoolRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "connection_id", nullable = false)
    private Long connectionId;

    /** The OFFER listing the ride was on. */
    @Column(name = "listing_id")
    private Long listingId;

    @Column(name = "rater_user_id", nullable = false)
    private Integer raterUserId;

    @Column(name = "rated_user_id", nullable = false)
    private Integer ratedUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rated_role", nullable = false, length = 20)
    private CarpoolRatingRole ratedRole;

    @Column(nullable = false)
    private Integer rating;

    @Column(length = 500)
    private String comment;

    @Column(name = "is_deleted")
    private Boolean isDeleted;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (isDeleted == null) {
            isDeleted = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
