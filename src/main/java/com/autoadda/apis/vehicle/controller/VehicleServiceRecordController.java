package com.autoadda.apis.vehicle.controller;

import com.autoadda.apis.vehicle.request.BulkVehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.request.VehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.response.GenericResponse;
import com.autoadda.apis.vehicle.service.VehicleServiceRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/vehicle-service-records")
@RequiredArgsConstructor
public class VehicleServiceRecordController {

    private final VehicleServiceRecordService serviceRecordService;

    @PostMapping
    public GenericResponse createRecord(
            @RequestHeader("X-Auto-Adda-Id") String userId,
            @Valid @RequestBody VehicleServiceRecordRequest request) {
        return serviceRecordService.createRecord(request, Long.parseLong(userId));
    }

    @PostMapping("/bulk")
    public GenericResponse createBulk(
            @RequestHeader("X-Auto-Adda-Id") String userId,
            @Valid @RequestBody BulkVehicleServiceRecordRequest request) {
        return serviceRecordService.createBulk(request, Long.parseLong(userId));
    }

    @GetMapping("/vehicle/{vehicleId}")
    public GenericResponse getByVehicle(
            @RequestHeader("X-Auto-Adda-Id") String userId,
            @PathVariable Long vehicleId) {
        return serviceRecordService.getByVehicle(vehicleId, Long.parseLong(userId));
    }

    @PutMapping("/{id}")
    public GenericResponse updateRecord(
            @RequestHeader("X-Auto-Adda-Id") String userId,
            @PathVariable Long id,
            @Valid @RequestBody VehicleServiceRecordRequest request) {
        return serviceRecordService.updateRecord(id, request, Long.parseLong(userId));
    }

    @DeleteMapping("/{id}")
    public GenericResponse deleteRecord(
            @RequestHeader("X-Auto-Adda-Id") String userId,
            @PathVariable Long id) {
        return serviceRecordService.deleteRecord(id, Long.parseLong(userId));
    }
}
