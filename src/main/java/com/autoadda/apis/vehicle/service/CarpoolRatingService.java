package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.request.CarpoolRatingRequest;
import com.autoadda.apis.vehicle.response.GenericResponse;

public interface CarpoolRatingService {

    GenericResponse rate(Long connectionId, Integer userId, CarpoolRatingRequest request);

    GenericResponse updateRating(Long connectionId, Integer userId, CarpoolRatingRequest request);

    GenericResponse getRatingStatus(Long connectionId, Integer userId);
}
