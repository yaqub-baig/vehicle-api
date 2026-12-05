package com.autoadda.apis.vehicle.controller;

import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.enums.DriverGender;
import com.autoadda.apis.vehicle.enums.LanguageSpoken;
import com.autoadda.apis.vehicle.request.CarpoolListingRequest;
import com.autoadda.apis.vehicle.response.GenericResponse;
import com.autoadda.apis.vehicle.service.CarpoolListingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@CrossOrigin("*")
@RestController
@RequestMapping("/carpool-listings")
@RequiredArgsConstructor
public class CarpoolListingController {

    private final CarpoolListingService listingService;

    @PostMapping
    public GenericResponse createListing(
            @Valid @RequestBody CarpoolListingRequest request,
            @RequestHeader("X-Auto-Adda-Id") String userId) {
        return listingService.createListing(request, Integer.parseInt(userId));
    }

    @PutMapping("/{id}")
    public GenericResponse updateListing(
            @PathVariable Long id,
            @Valid @RequestBody CarpoolListingRequest request,
            @RequestHeader("X-Auto-Adda-Id") String userId) {
        return listingService.updateListing(id, request, Integer.parseInt(userId));
    }

    @PutMapping("/{id}/cancel")
    public GenericResponse cancelListing(
            @PathVariable Long id,
            @RequestHeader("X-Auto-Adda-Id") String userId) {
        return listingService.cancelListing(id, Integer.parseInt(userId));
    }

    @PutMapping("/{id}/complete")
    public GenericResponse completeListing(
            @PathVariable Long id,
            @RequestHeader("X-Auto-Adda-Id") String userId) {
        return listingService.completeListing(id, Integer.parseInt(userId));
    }

    @GetMapping("/{id}")
    public GenericResponse getListingById(@PathVariable Long id) {
        return listingService.getListingById(id);
    }

    @GetMapping("/my-listings")
    public GenericResponse getMyListings(
            @RequestHeader("X-Auto-Adda-Id") String userId,
            @RequestParam(required = false) CarpoolListingType type) {
        return listingService.getMyListings(Integer.parseInt(userId), type);
    }

    @GetMapping("/{id}/matches")
    public GenericResponse getMatches(
            @PathVariable Long id,
            @RequestHeader("X-Auto-Adda-Id") String userId) {
        return listingService.getMatchesForListing(id, Integer.parseInt(userId));
    }

    @GetMapping("/browse")
    public GenericResponse browse(
            @RequestParam CarpoolListingType type,
            @RequestParam(required = false) Long originTerritoryAreaId,
            @RequestParam(required = false) Long destinationTerritoryAreaId,
            @RequestParam(required = false) CarpoolFrequency frequency,
            @RequestParam(required = false) CarpoolTripDirection tripDirection,
            @RequestParam(required = false) DriverGender driverGender,
            @RequestParam(required = false) Long nationalityCountryId,
            @RequestParam(required = false) LanguageSpoken language) {
        return listingService.browseListings(type, originTerritoryAreaId, destinationTerritoryAreaId,
                frequency, tripDirection, driverGender, nationalityCountryId, language);
    }

    /**
     * GET /carpool-listings/languages
     * Returns all supported language values for the languagesSpoken filter and form.
     */
    @GetMapping("/languages")
    public GenericResponse getLanguages() {
        List<String> languages = Arrays.stream(LanguageSpoken.values())
                .map(Enum::name)
                .toList();
        return GenericResponse.builder()
                .status("success")
                .code("200")
                .message("Languages retrieved successfully")
                .body(languages)
                .build();
    }
}
