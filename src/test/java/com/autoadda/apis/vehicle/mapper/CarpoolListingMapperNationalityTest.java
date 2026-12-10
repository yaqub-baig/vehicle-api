package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.dao.CountryRepository;
import com.autoadda.apis.vehicle.dao.StateTerritoryRepository;
import com.autoadda.apis.vehicle.dao.TerritoryAreaRepository;
import com.autoadda.apis.vehicle.entity.CarpoolListing;
import com.autoadda.apis.vehicle.entity.Country;
import com.autoadda.apis.vehicle.entity.StateTerritory;
import com.autoadda.apis.vehicle.entity.TerritoryArea;
import com.autoadda.apis.vehicle.enums.CarpoolListingType;
import com.autoadda.apis.vehicle.exception.InvalidInputException;
import com.autoadda.apis.vehicle.request.AddressRequest;
import com.autoadda.apis.vehicle.request.CarpoolListingRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/** Carpool listings take and return nationality as an ISO 3166-1 alpha-2 code. */
@ExtendWith(MockitoExtension.class)
class CarpoolListingMapperNationalityTest {

    @Mock private CountryRepository countryRepository;
    @Mock private StateTerritoryRepository stateTerritoryRepository;
    @Mock private TerritoryAreaRepository territoryAreaRepository;
    @Mock private CountryMapper countryMapper;
    @Mock private StateTerritoryMapper stateTerritoryMapper;
    @Mock private TerritoryAreaMapper territoryAreaMapper;
    @Mock private StreetMapper streetMapper;
    @Mock private MediaFileMapper mediaFileMapper;
    @InjectMocks private CarpoolListingMapper mapper;

    @BeforeEach
    void setUp() {
        lenient().when(countryRepository.findById(any())).thenReturn(Optional.of(new Country()));
        lenient().when(stateTerritoryRepository.findById(any())).thenReturn(Optional.of(new StateTerritory()));
        lenient().when(territoryAreaRepository.findById(any())).thenReturn(Optional.of(new TerritoryArea()));
    }

    private static CarpoolListingRequest request(String nationality) {
        AddressRequest address = new AddressRequest();
        address.setCountryId(1L);
        address.setStateTerritoryId(1L);
        address.setTerritoryAreaId(1L);
        CarpoolListingRequest req = new CarpoolListingRequest();
        req.setType(CarpoolListingType.SEEKER);
        req.setOriginAddress(address);
        req.setDestinationAddress(address);
        req.setNationality(nationality);
        return req;
    }

    @Test
    void storesNormalizedIsoCode() {
        CarpoolListing listing = mapper.toEntity(request(" ae "), 7);
        assertEquals("AE", listing.getNationality());
    }

    @Test
    void nationalityIsOptional() {
        assertNull(mapper.toEntity(request(null), 7).getNationality());
    }

    @Test
    void rejectsNonIsoNationality() {
        assertThrows(InvalidInputException.class, () -> mapper.toEntity(request("UAE"), 7));
    }

    @Test
    void updateReplacesNationality() {
        CarpoolListing listing = mapper.toEntity(request("IN"), 7);
        mapper.applyUpdate(listing, request("pk"));
        assertEquals("PK", listing.getNationality());
    }

    @Test
    void responseReturnsIsoCode() {
        CarpoolListing listing = mapper.toEntity(request("AE"), 7);
        assertEquals("AE", mapper.toResponse(listing).getNationality());
    }
}
