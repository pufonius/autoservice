package com.autoservice.repository;

import com.autoservice.model.FuelLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FuelLogRepository extends JpaRepository<FuelLog, Long> {

    List<FuelLog> findByVehicleIdOrderByOdometerAsc(Long vehicleId);
}