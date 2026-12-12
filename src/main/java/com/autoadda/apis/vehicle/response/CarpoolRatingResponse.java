package com.autoadda.apis.vehicle.response;

import com.autoadda.apis.vehicle.enums.CarpoolRatingRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarpoolRatingResponse {
    private Long id;
    private Long connectionId;
    private Long listingId;
    private Integer raterUserId;
    private Integer ratedUserId;
    private CarpoolRatingRole ratedRole;
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
