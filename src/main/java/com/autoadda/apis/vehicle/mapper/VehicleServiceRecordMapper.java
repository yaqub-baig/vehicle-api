package com.autoadda.apis.vehicle.mapper;

import com.autoadda.apis.vehicle.entity.VehicleServiceRecord;
import com.autoadda.apis.vehicle.enums.ServiceRecordSource;
import com.autoadda.apis.vehicle.request.VehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.response.VehicleServiceRecordResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VehicleServiceRecordMapper {

    public VehicleServiceRecord toEntity(VehicleServiceRecordRequest request, ServiceRecordSource source) {
        return VehicleServiceRecord.builder()
                .vehicleId(request.getVehicleId())
                .source(source)
                .serviceType(request.getServiceType())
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
        entity.setServiceType(request.getServiceType());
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
}
