package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.clients.AuthClient;
import com.autoadda.apis.vehicle.dao.CountryRepository;
import com.autoadda.apis.vehicle.dao.MediaFileRepository;
import com.autoadda.apis.vehicle.dao.StateTerritoryRepository;
import com.autoadda.apis.vehicle.dao.StreetRepository;
import com.autoadda.apis.vehicle.dao.TerritoryAreaRepository;
import com.autoadda.apis.vehicle.dao.VehicleDetailsRepository;
import com.autoadda.apis.vehicle.entity.Address;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.entity.MediaFile;
import com.autoadda.apis.vehicle.entity.Street;
import com.autoadda.apis.vehicle.entity.VehicleDetails;
import com.autoadda.apis.vehicle.enums.CarpoolFrequency;
import com.autoadda.apis.vehicle.enums.CarpoolListingStatus;
import com.autoadda.apis.vehicle.enums.CarpoolTripDirection;
import com.autoadda.apis.vehicle.entity.Country;
import com.autoadda.apis.vehicle.exception.ResourceNotFoundException;
import com.autoadda.apis.vehicle.request.AddressRequest;
import com.autoadda.apis.vehicle.request.CarpoolListingRequest;
import com.autoadda.apis.vehicle.response.AddressResponse;
import com.autoadda.apis.vehicle.response.CarpoolListingResponse;
import com.autoadda.apis.vehicle.response.CarpoolVehicleResponse;
import com.autoadda.apis.vehicle.response.UserResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class CarpoolListingMapper {

    private final AuthClient authClient;
    private final CountryRepository countryRepository;
    private final StateTerritoryRepository stateTerritoryRepository;
    private final TerritoryAreaRepository territoryAreaRepository;
    private final StreetRepository streetRepository;
    private final MediaFileRepository mediaFileRepository;
    private final VehicleDetailsRepository vehicleDetailsRepository;
    private final CountryMapper countryMapper;
    private final StateTerritoryMapper stateTerritoryMapper;
    private final TerritoryAreaMapper territoryAreaMapper;
    private final StreetMapper streetMapper;
    private final MediaFileMapper mediaFileMapper;

    public CarpoolListing toEntity(CarpoolListingRequest request, Integer userId) {
        return CarpoolListing.builder()
                .userId(userId)
                .type(request.getType())
                .originAddress(toAddress(request.getOriginAddress()))
                .destinationAddress(toAddress(request.getDestinationAddress()))
                .travelDateTime(request.getTravelDateTime())
                .returnDateTime(request.getReturnDateTime())
                .budget(request.getBudget())
                .availableSeats(request.getAvailableSeats())
                .carDescription(request.getCarDescription())
                .vehicleDetails(resolveVehicleDetails(request.getVehicleDetailsId()))
                .images(resolveImages(request.getImageIds()))
                .frequency(request.getFrequency() != null ? request.getFrequency() : CarpoolFrequency.ONE_TIME)
                .tripDirection(request.getTripDirection() != null ? request.getTripDirection() : CarpoolTripDirection.ONE_WAY)
                .driverGender(request.getDriverGender())
                .driverGenderPreference(request.getDriverGenderPreference())
                .nationality(resolveNationality(request.getNationalityCountryId()))
                .languagesSpoken(request.getLanguagesSpoken() != null ? new HashSet<>(request.getLanguagesSpoken()) : new HashSet<>())
                .status(CarpoolListingStatus.ACTIVE)
                .isDeleted(false)
                .build();
    }

    public void applyUpdate(CarpoolListing entity, CarpoolListingRequest request) {
        entity.setType(request.getType());
        entity.setOriginAddress(toAddress(request.getOriginAddress()));
        entity.setDestinationAddress(toAddress(request.getDestinationAddress()));
        entity.setTravelDateTime(request.getTravelDateTime());
        entity.setReturnDateTime(request.getReturnDateTime());
        entity.setBudget(request.getBudget());
        entity.setAvailableSeats(request.getAvailableSeats());
        entity.setCarDescription(request.getCarDescription());
        entity.setVehicleDetails(resolveVehicleDetails(request.getVehicleDetailsId()));
        entity.setImages(resolveImages(request.getImageIds()));
        if (request.getFrequency() != null) entity.setFrequency(request.getFrequency());
        if (request.getTripDirection() != null) entity.setTripDirection(request.getTripDirection());
        entity.setDriverGender(request.getDriverGender());
        entity.setDriverGenderPreference(request.getDriverGenderPreference());
        entity.setNationality(resolveNationality(request.getNationalityCountryId()));
        if (request.getLanguagesSpoken() != null) {
            entity.setLanguagesSpoken(new HashSet<>(request.getLanguagesSpoken()));
        }
    }

    private Address toAddress(AddressRequest request) {
        Street street = request.getStreetId() != null
                ? streetRepository.findById(request.getStreetId())
                        .orElseThrow(() -> new ResourceNotFoundException("Street not found"))
                : null;

        return Address.builder()
                .country(countryRepository.findById(request.getCountryId())
                        .orElseThrow(() -> new ResourceNotFoundException("Country not found")))
                .stateTerritory(stateTerritoryRepository.findById(request.getStateTerritoryId())
                        .orElseThrow(() -> new ResourceNotFoundException("State/territory not found")))
                .territoryArea(territoryAreaRepository.findById(request.getTerritoryAreaId())
                        .orElseThrow(() -> new ResourceNotFoundException("Territory area not found")))
                .street(street)
                .googleMapsUrl(request.getGoogleMapsUrl())
                .landmark(request.getLandmark())
                .build();
    }

    private AddressResponse toAddressResponse(Address address) {
        if (address == null) {
            return null;
        }
        return AddressResponse.builder()
                .country(countryMapper.toResponse(address.getCountry()))
                .stateTerritory(stateTerritoryMapper.toResponse(address.getStateTerritory()))
                .territoryArea(territoryAreaMapper.toResponse(address.getTerritoryArea()))
                .street(streetMapper.toResponse(address.getStreet()))
                .googleMapsUrl(address.getGoogleMapsUrl())
                .landmark(address.getLandmark())
                .build();
    }

    public CarpoolListingResponse toResponse(CarpoolListing entity) {
        if (entity == null) {
            return null;
        }

        CarpoolListingResponse.CarpoolListingResponseBuilder builder = CarpoolListingResponse.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .type(entity.getType())
                .originAddress(toAddressResponse(entity.getOriginAddress()))
                .destinationAddress(toAddressResponse(entity.getDestinationAddress()))
                .travelDateTime(entity.getTravelDateTime())
                .returnDateTime(entity.getReturnDateTime())
                .budget(entity.getBudget())
                .availableSeats(entity.getAvailableSeats())
                .carDescription(entity.getCarDescription())
                .vehicleDetails(toVehicleResponse(entity.getVehicleDetails()))
                .images(entity.getImages() != null
                        ? entity.getImages().stream().map(mediaFileMapper::toResponse).toList()
                        : List.of())
                .status(entity.getStatus())
                .frequency(entity.getFrequency())
                .tripDirection(entity.getTripDirection())
                .driverGender(entity.getDriverGender())
                .driverGenderPreference(entity.getDriverGenderPreference())
                .nationality(entity.getNationality() != null ? countryMapper.toResponse(entity.getNationality()) : null)
                .languagesSpoken(entity.getLanguagesSpoken())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt());

        try {
            UserResponse poster = authClient.getUser(entity.getUserId());
            if (poster != null) {
                builder.posterName(poster.getName());
            }
        } catch (Exception e) {
            log.warn("Failed to fetch poster details for ID {}: {}", entity.getUserId(), e.getMessage());
        }

        return builder.build();
    }

    public List<CarpoolListingResponse> toResponseList(List<CarpoolListing> entities) {
        if (entities == null) {
            return List.of();
        }
        return entities.stream().map(this::toResponse).toList();
    }

    private CarpoolVehicleResponse toVehicleResponse(VehicleDetails vehicle) {
        if (vehicle == null) return null;
        return CarpoolVehicleResponse.builder()
                .id(vehicle.getId())
                .brand(vehicle.getBrand())
                .model(vehicle.getModel())
                .year(vehicle.getYear())
                .vehicleColor(vehicle.getVehicleColor())
                .nickName(vehicle.getNickName())
                .mainImageId(vehicle.getMainImageId())
                .build();
    }

    private VehicleDetails resolveVehicleDetails(Integer vehicleDetailsId) {
        if (vehicleDetailsId == null) return null;
        return vehicleDetailsRepository.findById(vehicleDetailsId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
    }

    private List<MediaFile> resolveImages(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) return new ArrayList<>();
        return mediaFileRepository.findAllById(imageIds);
    }

    private Country resolveNationality(Long countryId) {
        if (countryId == null) return null;
        return countryRepository.findById(countryId)
                .orElseThrow(() -> new ResourceNotFoundException("Nationality country not found"));
    }
}
