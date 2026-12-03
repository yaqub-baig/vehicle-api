package com.autoadda.apis.vehicle.dao;

import com.autoadda.apis.vehicle.entity.VehicleServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehicleServiceRecordRepository extends JpaRepository<VehicleServiceRecord, Long> {

    List<VehicleServiceRecord> findByVehicleIdAndIsDeletedFalseOrderByServiceDateDesc(Long vehicleId);

    Optional<VehicleServiceRecord> findByIdAndIsDeletedFalse(Long id);
}
