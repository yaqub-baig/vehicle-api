package com.autoadda.apis.vehicle.response;

import com.autoadda.apis.vehicle.enums.CarpoolRatingRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Whether the caller may rate the other party on a connection, and their rating if they already gave one. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarpoolRatingStatusResponse {
    private Long connectionId;
    /** True when the ride has happened and the caller may rate (or edit their rating). */
    private boolean canRate;
    /** Why canRate is false; null when it's true. */
    private String reason;
    /** The person the caller would rate, and the role they're rated in. */
    private Integer ratedUserId;
    private CarpoolRatingRole ratedRole;
    /** The caller's existing rating, or null. */
    private CarpoolRatingResponse myRating;
}
