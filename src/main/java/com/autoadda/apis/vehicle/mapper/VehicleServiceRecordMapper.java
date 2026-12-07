package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.entity.VehicleServiceRecord;
import com.autoadda.apis.vehicle.enums.ServiceRecordSource;
import com.autoadda.apis.vehicle.enums.ServiceType;
import com.autoadda.apis.vehicle.request.VehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.response.VehicleServiceRecordResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VehicleServiceRecordMapper {

    public VehicleServiceRecord toEntity(VehicleServiceRecordRequest request, ServiceRecordSource source) {
        ServiceType resolved = resolveServiceType(request.getServiceType());
        return VehicleServiceRecord.builder()
                .vehicleId(request.getVehicleId())
                .source(source)
                .serviceType(resolved)
                .customServiceType(customLabel(resolved, request.getServiceType()))
                .serviceDate(request.getServiceDate())
                .mileageAtService(request.getMileageAtService())
                .serviceDescription(request.getServiceDescription())
                .cost(request.getCost())
                .nextServiceDate(request.getNextServiceDate())
                .nextServiceMileage(request.getNextServiceMileage())
                .serviceCenterName(request.getServiceCenterName())
                .isDeleted(false)
                .build();
    }

    public void applyUpdate(VehicleServiceRecord entity, VehicleServiceRecordRequest request) {
        ServiceType resolved = resolveServiceType(request.getServiceType());
        entity.setServiceType(resolved);
        entity.setCustomServiceType(customLabel(resolved, request.getServiceType()));
        entity.setServiceDate(request.getServiceDate());
        entity.setMileageAtService(request.getMileageAtService());
        entity.setServiceDescription(request.getServiceDescription());
        entity.setCost(request.getCost());
        entity.setNextServiceDate(request.getNextServiceDate());
        entity.setNextServiceMileage(request.getNextServiceMileage());
        entity.setServiceCenterName(request.getServiceCenterName());
    }

    public VehicleServiceRecordResponse toResponse(VehicleServiceRecord entity) {
        if (entity == null) return null;
        return VehicleServiceRecordResponse.builder()
                .id(entity.getId())
                .vehicleId(entity.getVehicleId())
                .source(entity.getSource())
                .externalWorkOrderId(entity.getExternalWorkOrderId())
                .serviceType(entity.getServiceType())
                .customServiceType(entity.getCustomServiceType())
                .serviceDate(entity.getServiceDate())
                .mileageAtService(entity.getMileageAtService())
                .serviceDescription(entity.getServiceDescription())
                .cost(entity.getCost())
                .nextServiceDate(entity.getNextServiceDate())
                .nextServiceMileage(entity.getNextServiceMileage())
                .serviceCenterName(entity.getServiceCenterName())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public List<VehicleServiceRecordResponse> toResponseList(List<VehicleServiceRecord> entities) {
        if (entities == null) return List.of();
        return entities.stream().map(this::toResponse).toList();
    }

    // Normalises "Oil Change", "OIL_CHANGE", "oil-change" etc. to the enum.
    // Returns OTHER for anything unrecognised.
    private ServiceType resolveServiceType(String raw) {
        if (raw == null) return null;
        try {
            return ServiceType.valueOf(raw.trim().toUpperCase().replace(" ", "_").replace("-", "_"));
        } catch (IllegalArgumentException e) {
            return ServiceType.OTHER;
        }
    }

    // Returns the original raw string only when it mapped to OTHER and wasn't literally "other".
    private String customLabel(ServiceType resolved, String raw) {
        if (resolved != ServiceType.OTHER || raw == null) return null;
        if (raw.trim().equalsIgnoreCase("OTHER")) return null;
        return raw.trim();
    }
}
