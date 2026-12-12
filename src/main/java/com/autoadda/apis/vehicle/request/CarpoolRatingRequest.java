package com.autoadda.apis.vehicle.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CarpoolRatingRequest {
    /** 1–5 stars. */
    private Integer rating;
    /** Optional, up to 500 characters. */
    private String comment;
}
