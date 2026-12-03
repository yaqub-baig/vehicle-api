package com.autoadda.apis.vehicle.service;

import com.autoadda.apis.vehicle.request.BulkVehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.request.VehicleServiceRecordRequest;
import com.autoadda.apis.vehicle.response.GenericResponse;

public interface VehicleServiceRecordService {

    GenericResponse createRecord(VehicleServiceRecordRequest request, Long userId);

    GenericResponse createBulk(BulkVehicleServiceRecordRequest request, Long userId);

    GenericResponse getByVehicle(Long vehicleId, Long userId);

    GenericResponse updateRecord(Long recordId, VehicleServiceRecordRequest request, Long userId);

    GenericResponse deleteRecord(Long recordId, Long userId);
}
