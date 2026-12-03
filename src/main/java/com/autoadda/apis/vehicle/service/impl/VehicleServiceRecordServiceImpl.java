package com.autoadda.apis.vehicle.service.impl;

import com.autoadda.apis.vehicle.clients.GarageClient;
import com.autoadda.apis.vehicle.dao.VehicleServiceRecordRepository;
import com.autoadda.apis.vehicle.entity.VehicleServiceRecord;
import com.autoadda.apis.vehicle.enums.ServiceRecordSource;
import com.autoadda.apis.vehicle.mapper.VehicleServiceRecordMapper;
import com.autoadda.apis.vehicle.request.BulkVehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.request.VehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.response.GenericResponse;
import com.autoadda.apis.vehicle.response.VehicleServiceHistoryResponse;
import com.autoadda.apis.vehicle.response.VehicleServiceRecordResponse;
import com.autoadda.apis.vehicle.service.VehicleServiceRecordService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class VehicleServiceRecordServiceImpl implements VehicleServiceRecordService {

    private static final String SUCCESS = "success";
    private static final String ERROR = "error";

    private final VehicleServiceRecordRepository repository;
    private final VehicleServiceRecordMapper mapper;
    private final GarageClient garageClient;

    @Override
    @Transactional
    public GenericResponse createRecord(VehicleServiceRecordRequest request, Long userId) {
        VehicleServiceRecord record = mapper.toEntity(request, ServiceRecordSource.MANUAL);
        repository.save(record);
        return GenericResponse.builder()
                .status(SUCCESS).code("201")
                .message("Service record created successfully")
                .body(mapper.toResponse(record))
                .build();
    }

    @Override
    @Transactional
    public GenericResponse createBulk(BulkVehicleServiceRecordRequest request, Long userId) {
        List<VehicleServiceRecord> records = request.getRecords().stream()
                .map(r -> {
                    r.setVehicleId(request.getVehicleId());
                    return mapper.toEntity(r, ServiceRecordSource.IMPORTED);
                })
                .toList();
        repository.saveAll(records);
        return GenericResponse.builder()
                .status(SUCCESS).code("201")
                .message(records.size() + " service records imported successfully")
                .body(mapper.toResponseList(records))
                .build();
    }

    @Override
    public GenericResponse getByVehicle(Long vehicleId, Long userId) {
        List<VehicleServiceRecord> records =
                repository.findByVehicleIdAndIsDeletedFalseOrderByServiceDateDesc(vehicleId);

        List<VehicleServiceRecordResponse> responses = mapper.toResponseList(records);

        // Enrich GARAGE_WORK_ORDER records with live status from garage-api
        boolean hasGarageRecords = records.stream()
                .anyMatch(r -> r.getSource() == ServiceRecordSource.GARAGE_WORK_ORDER
                        && r.getExternalWorkOrderId() != null);

        if (hasGarageRecords) {
            enrichGarageStatus(vehicleId.intValue(), responses);
        }

        return GenericResponse.builder()
                .status(SUCCESS).code("200")
                .message("Service records retrieved successfully")
                .body(responses)
                .build();
    }

    @Override
    @Transactional
    public GenericResponse updateRecord(Long recordId, VehicleServiceRecordRequest request, Long userId) {
        Optional<VehicleServiceRecord> opt = repository.findByIdAndIsDeletedFalse(recordId);
        if (opt.isEmpty()) {
            return GenericResponse.builder()
                    .status(ERROR).code("404")
                    .message("Service record not found")
                    .build();
        }
        VehicleServiceRecord record = opt.get();
        if (record.getSource() == ServiceRecordSource.GARAGE_WORK_ORDER) {
            return GenericResponse.builder()
                    .status(ERROR).code("400")
                    .message("Garage work order records cannot be edited — update them in the garage system")
                    .build();
        }
        mapper.applyUpdate(record, request);
        repository.save(record);
        return GenericResponse.builder()
                .status(SUCCESS).code("200")
                .message("Service record updated successfully")
                .body(mapper.toResponse(record))
                .build();
    }

    @Override
    @Transactional
    public GenericResponse deleteRecord(Long recordId, Long userId) {
        Optional<VehicleServiceRecord> opt = repository.findByIdAndIsDeletedFalse(recordId);
        if (opt.isEmpty()) {
            return GenericResponse.builder()
                    .status(ERROR).code("404")
                    .message("Service record not found")
                    .build();
        }
        VehicleServiceRecord record = opt.get();
        record.setIsDeleted(true);
        repository.save(record);
        return GenericResponse.builder()
                .status(SUCCESS).code("200")
                .message("Service record deleted successfully")
                .build();
    }

    private void enrichGarageStatus(Integer vehicleId, List<VehicleServiceRecordResponse> responses) {
        try {
            ResponseEntity<List<VehicleServiceHistoryResponse>> garageResponse =
                    garageClient.getWorkOrdersByVehicleId(vehicleId);
            List<VehicleServiceHistoryResponse> workOrders = garageResponse.getBody();
            if (workOrders == null) return;

            Map<Integer, String> statusByWorkOrderId = workOrders.stream()
                    .collect(Collectors.toMap(VehicleServiceHistoryResponse::getId,
                            VehicleServiceHistoryResponse::getStatus,
                            (a, b) -> a));

            responses.stream()
                    .filter(r -> r.getSource() == ServiceRecordSource.GARAGE_WORK_ORDER
                            && r.getExternalWorkOrderId() != null)
                    .forEach(r -> r.setGarageStatus(statusByWorkOrderId.get(r.getExternalWorkOrderId())));
        } catch (FeignException e) {
            log.warn("Could not enrich garage status for vehicle {}: {}", vehicleId, e.getMessage());
        }
    }
}
