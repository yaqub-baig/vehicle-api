package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.dao.CompanyRepository;
import com.autoadda.apis.vehicle.dao.MediaFileRepository;
import com.autoadda.apis.vehicle.entity.CatalogueOffering;
import com.autoadda.apis.vehicle.entity.Company;
import com.autoadda.apis.vehicle.enums.*;
import com.autoadda.apis.vehicle.exception.InvalidInputException;
import com.autoadda.apis.vehicle.request.CatalogueOfferingRequest;
import com.autoadda.apis.vehicle.response.CatalogueOfferingResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Vehicle details on a showroom offering: create, partial update and response. */
@ExtendWith(MockitoExtension.class)
class CatalogueOfferingMapperDetailsTest {

    @Mock private MediaFileRepository mediaFileRepository;
    @Mock private CompanyRepository companyRepository;
    @InjectMocks private CatalogueOfferingMapper mapper;

    private static CatalogueOfferingRequest baseRequest() {
        CatalogueOfferingRequest r = new CatalogueOfferingRequest();
        r.setBrand("BMW");
        r.setModel("X5");
        r.setModelYear(2026);
        r.setIndicativePrice(new BigDecimal("450000"));
        return r;
    }

    private static CatalogueOfferingRequest fullRequest() {
        CatalogueOfferingRequest r = baseRequest();
        r.setBodyType("suv");
        r.setSeats(5);
        r.setDoors(5);
        r.setRegionalSpec("GCC");
        r.setFuelType("Plug-in hybrid");
        r.setEngineSizeLitres(new BigDecimal("3.0"));
        r.setCylinders(6);
        r.setHorsepower(489);
        r.setTorqueNm(700);
        r.setTransmission("automatic");
        r.setDrivetrain("AWD");
        r.setTopSpeedKmh(250);
        r.setAcceleration0To100(new BigDecimal("4.8"));
        r.setFuelEconomyL100km(new BigDecimal("1.7"));
        r.setElectricRangeKm(94);
        r.setBatteryKwh(new BigDecimal("25.7"));
        r.setExteriorColours(List.of("Carbon Black", "Mineral White"));
        r.setInteriorColours(List.of("Cognac leather"));
        r.setFeatures(List.of("PANORAMIC_ROOF", "LEATHER_SEATS", "CAMERA_360"));
        r.setStockStatus("in_stock");
        r.setDeliveryWeeks(0);
        r.setUnitsAvailable(3);
        return r;
    }

    @Test
    void createSetsEveryDetail() {
        CatalogueOffering o = mapper.toEntity(fullRequest(), 12L);

        assertEquals(CatalogueBodyType.SUV, o.getBodyType());
        assertEquals(5, o.getSeats());
        assertEquals(CatalogueRegionalSpec.GCC, o.getRegionalSpec());
        assertEquals(CatalogueOfferingCondition.NEW, o.getCondition());
        assertEquals(CatalogueFuelType.PLUG_IN_HYBRID, o.getFuelType());
        assertEquals(489, o.getHorsepower());
        assertEquals(CatalogueTransmission.AUTOMATIC, o.getTransmission());
        assertEquals(CatalogueDrivetrain.AWD, o.getDrivetrain());
        assertEquals(new BigDecimal("4.8"), o.getAcceleration0To100());
        assertEquals(List.of("Carbon Black", "Mineral White"), o.getExteriorColours());
        assertEquals(List.of("Cognac leather"), o.getInteriorColours());
        assertEquals(Set.of("PANORAMIC_ROOF", "LEATHER_SEATS", "CAMERA_360"), o.getFeatures());
        assertEquals(CatalogueStockStatus.IN_STOCK, o.getStockStatus());
        assertEquals(3, o.getUnitsAvailable());
    }

    @Test
    void createWithoutDetailsStillWorksAndDefaultsToNew() {
        CatalogueOffering o = mapper.toEntity(baseRequest(), 12L);

        assertEquals(CatalogueOfferingCondition.NEW, o.getCondition());
        assertNull(o.getBodyType());
        assertTrue(o.getExteriorColours().isEmpty());
        assertTrue(o.getFeatures().isEmpty());
    }

    @Test
    void createWithDemoCondition() {
        CatalogueOfferingRequest r = baseRequest();
        r.setCondition("demo");
        assertEquals(CatalogueOfferingCondition.DEMO, mapper.toEntity(r, 12L).getCondition());
    }

    @Test
    void createRefusesBadChoiceAndModifiedFeature() {
        CatalogueOfferingRequest badBody = baseRequest();
        badBody.setBodyType("TRUCK");
        assertThrows(InvalidInputException.class, () -> mapper.toEntity(badBody, 12L));

        CatalogueOfferingRequest modified = baseRequest();
        modified.setFeatures(List.of("BODY_KIT"));
        assertThrows(InvalidInputException.class, () -> mapper.toEntity(modified, 12L));
    }

    @Test
    void updateWithoutDetailsKeepsThem() {
        CatalogueOffering o = mapper.toEntity(fullRequest(), 12L);

        mapper.applyUpdate(o, baseRequest());

        assertEquals(CatalogueBodyType.SUV, o.getBodyType());
        assertEquals(489, o.getHorsepower());
        assertEquals(List.of("Carbon Black", "Mineral White"), o.getExteriorColours());
        assertEquals(3, o.getFeatures().size());
        assertEquals(CatalogueStockStatus.IN_STOCK, o.getStockStatus());
    }

    @Test
    void updateReplacesSentFieldsAndEmptyListsClear() {
        CatalogueOffering o = mapper.toEntity(fullRequest(), 12L);
        CatalogueOfferingRequest r = baseRequest();
        r.setHorsepower(530);
        r.setStockStatus("ARRIVING_SOON");
        r.setDeliveryWeeks(6);
        r.setExteriorColours(List.of());
        r.setInteriorColours(List.of("Black Vernasca"));
        r.setFeatures(List.of());

        mapper.applyUpdate(o, r);

        assertEquals(530, o.getHorsepower());
        assertEquals(CatalogueStockStatus.ARRIVING_SOON, o.getStockStatus());
        assertEquals(6, o.getDeliveryWeeks());
        assertTrue(o.getExteriorColours().isEmpty());
        assertEquals(List.of("Black Vernasca"), o.getInteriorColours());
        assertTrue(o.getFeatures().isEmpty());
        assertEquals(CatalogueFuelType.PLUG_IN_HYBRID, o.getFuelType());
    }

    @Test
    void updateWithBadValueChangesNoDetail() {
        CatalogueOffering o = mapper.toEntity(fullRequest(), 12L);
        CatalogueOfferingRequest r = baseRequest();
        r.setHorsepower(600);
        r.setExteriorColours(List.of("Frozen Grey"));
        r.setTransmission("SEMI_AUTO");

        assertThrows(InvalidInputException.class, () -> mapper.applyUpdate(o, r));

        assertEquals(489, o.getHorsepower());
        assertEquals(List.of("Carbon Black", "Mineral White"), o.getExteriorColours());
    }

    @Test
    void responseCarriesDetailsAndGroupsFeatures() {
        CatalogueOffering o = mapper.toEntity(fullRequest(), 12L);

        CatalogueOfferingResponse r = mapper.toResponse(o);

        assertEquals(CatalogueBodyType.SUV, r.getBodyType());
        assertEquals(CatalogueFuelType.PLUG_IN_HYBRID, r.getFuelType());
        assertEquals(489, r.getHorsepower());
        assertEquals(new BigDecimal("25.7"), r.getBatteryKwh());
        assertEquals(List.of("Carbon Black", "Mineral White"), r.getExteriorColours());
        assertEquals(List.of("LEATHER_SEATS"), r.getFeatures().getInterior().stream().map(i -> i.getCode()).toList());
        assertEquals(List.of("PANORAMIC_ROOF"), r.getFeatures().getExterior().stream().map(i -> i.getCode()).toList());
        assertEquals(List.of("CAMERA_360"), r.getFeatures().getFeatures().stream().map(i -> i.getCode()).toList());
        assertTrue(r.getFeatures().getModified().isEmpty());
        assertEquals(CatalogueStockStatus.IN_STOCK, r.getStockStatus());
    }

    @Test
    void responseCarriesShowroomNameAndAddress() {
        Company showroom = new Company();
        showroom.setId(12L);
        showroom.setName("AGMC");
        showroom.setShowroomAddress("Sheikh Zayed Road, Al Quoz 1, Dubai");
        when(companyRepository.findById(12L)).thenReturn(Optional.of(showroom));
        CatalogueOffering o = mapper.toEntity(baseRequest(), 12L);

        CatalogueOfferingResponse r = mapper.toResponse(o);

        assertEquals("AGMC", r.getCompanyName());
        assertEquals("Sheikh Zayed Road, Al Quoz 1, Dubai", r.getCompanyAddress());
    }

    @Test
    void unknownCompanyLeavesNameAndAddressEmpty() {
        when(companyRepository.findById(12L)).thenReturn(Optional.empty());
        CatalogueOffering o = mapper.toEntity(baseRequest(), 12L);

        CatalogueOfferingResponse r = mapper.toResponse(o);

        assertNull(r.getCompanyName());
        assertNull(r.getCompanyAddress());
    }
}
