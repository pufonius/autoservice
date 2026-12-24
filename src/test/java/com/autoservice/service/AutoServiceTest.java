package com.autoservice.service;

import com.autoservice.model.FuelLog;
import com.autoservice.model.MaintenancePlan;
import com.autoservice.model.Vehicle;
import com.autoservice.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoServiceTest {

    @Mock private VehicleRepository vehicleRepository;
    @Mock private FuelLogRepository fuelLogRepository;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private MaintenancePlanRepository maintenancePlanRepository;

    @InjectMocks private AutoService autoService;

    private Vehicle vehicle;
    private FuelLog log1;
    private FuelLog log2;

    @BeforeEach
    void setUp() {
        vehicle = new Vehicle();
        vehicle.setId(1L);
        vehicle.setBrandModel("Skoda Octavia A7");
        vehicle.setCurrentMileage(162000);

        log1 = new FuelLog();
        log1.setId(1L);
        log1.setOdometer(162540);
        log1.setLiters(42.5);
        log1.setPricePerLiter(54.50);
        log1.setFullTank(true);
        log1.setVehicle(vehicle);

        log2 = new FuelLog();
        log2.setId(2L);
        log2.setOdometer(163100);
        log2.setLiters(40.0);
        log2.setPricePerLiter(55.00);
        log2.setFullTank(true);
        log2.setVehicle(vehicle);
    }

    @Test
    void calculateAverageConsumption_twoFullTanks_returnsCorrectValue() {
        when(fuelLogRepository.findByVehicleIdOrderByOdometerAsc(1L))
                .thenReturn(List.of(log1, log2));

        double avg = autoService.calculateAverageConsumption(1L);

        // 40 л / (163100 - 162540) км * 100 = 7.14
        assertEquals(7.14, avg, 0.01);
    }

    @Test
    void calculateAverageConsumption_oneFullTank_returnsZero() {
        when(fuelLogRepository.findByVehicleIdOrderByOdometerAsc(1L))
                .thenReturn(List.of(log1));

        assertEquals(0.0, autoService.calculateAverageConsumption(1L));
    }

    @Test
    void calculateAverageConsumption_noLogs_returnsZero() {
        when(fuelLogRepository.findByVehicleIdOrderByOdometerAsc(1L))
                .thenReturn(List.of());

        assertEquals(0.0, autoService.calculateAverageConsumption(1L));
    }

    @Test
    void getStatusLabel_overdue_returnsOverdue() {
        MaintenancePlan plan = new MaintenancePlan();
        plan.setTaskName("Заміна оливи");
        plan.setIntervalKm(10000);
        plan.setIntervalMonths(12);
        plan.setLastDoneKm(150000);
        plan.setLastDoneDate(LocalDate.now().minusMonths(13));
        plan.setVehicle(vehicle);

        String status = autoService.getStatusLabel(plan, vehicle);
        assertEquals("ПРОСТРОЧЕНО", status);
    }

    @Test
    void getStatusLabel_approaching_returnsApproaching() {
        MaintenancePlan plan = new MaintenancePlan();
        plan.setTaskName("Заміна оливи");
        plan.setIntervalKm(10000);
        plan.setIntervalMonths(12);
        plan.setLastDoneKm(153000);
        plan.setLastDoneDate(LocalDate.now().minusMonths(1));
        plan.setVehicle(vehicle);

        String status = autoService.getStatusLabel(plan, vehicle);
        assertEquals("НАБЛИЖАЄТЬСЯ ТО", status);
    }

    @Test
    void getStatusLabel_normal_returnsNormal() {
        MaintenancePlan plan = new MaintenancePlan();
        plan.setTaskName("Заміна оливи");
        plan.setIntervalKm(20000);
        plan.setIntervalMonths(24);
        plan.setLastDoneKm(160000);
        plan.setLastDoneDate(LocalDate.now().minusMonths(1));
        plan.setVehicle(vehicle);

        String status = autoService.getStatusLabel(plan, vehicle);
        assertEquals("НОРМА", status);
    }

    @Test
    void addFuelLog_updatesVehicleMileageIfHigher() {
        FuelLog newLog = new FuelLog();
        newLog.setLogDate(LocalDate.now());
        newLog.setOdometer(163500);
        newLog.setLiters(40.0);
        newLog.setPricePerLiter(55.0);
        newLog.setFullTank(true);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(any(Vehicle.class))).thenReturn(vehicle);
        when(fuelLogRepository.save(any(FuelLog.class))).thenAnswer(i -> i.getArgument(0));

        autoService.addFuelLog(1L, newLog);

        assertEquals(163500, vehicle.getCurrentMileage());
        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void addFuelLog_lowerOdometer_throwsException() {
        FuelLog newLog = new FuelLog();
        newLog.setLogDate(LocalDate.now());
        newLog.setOdometer(160000); // меньше поточного 162000
        newLog.setLiters(40.0);
        newLog.setPricePerLiter(55.0);
        newLog.setFullTank(true);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        assertThrows(IllegalArgumentException.class, () -> autoService.addFuelLog(1L, newLog));
        assertEquals(162000, vehicle.getCurrentMileage());
    }

    @Test
    void addVehicle_emptyBrand_throwsException() {
        Vehicle v = new Vehicle();
        v.setBrandModel("   ");

        assertThrows(IllegalArgumentException.class, () -> autoService.addVehicle(v));
    }

    @Test
    void getVehicleById_notFound_throwsException() {
        when(vehicleRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> autoService.getVehicleById(999L));
    }
}
