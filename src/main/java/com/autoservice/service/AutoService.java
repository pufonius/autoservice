package com.autoservice.service;

import com.autoservice.model.*;
import com.autoservice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AutoService {

    private final VehicleRepository vehicleRepository;
    private final FuelLogRepository fuelLogRepository;
    private final ExpenseRepository expenseRepository;
    private final MaintenancePlanRepository maintenancePlanRepository;

    @Cacheable(value = "vehicles", key = "'all'")
    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    public Vehicle getVehicleById(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Авто не знайдено: " + id));
    }

    @CacheEvict(value = "vehicles", key = "'all'")
    @Transactional
    public Vehicle addVehicle(Vehicle vehicle) {
        if (vehicle.getBrandModel() == null || vehicle.getBrandModel().isBlank()) {
            throw new IllegalArgumentException("Марка авто обов'язкова");
        }
        if (vehicle.getCurrentMileage() < 0) {
            throw new IllegalArgumentException("Пробіг не може бути від'ємним");
        }
        return vehicleRepository.save(vehicle);
    }

    @CacheEvict(value = {"vehicles", "avgConsumption", "totalExpenses"}, allEntries = true)
    @Transactional
    public void deleteVehicle(Long id) {
        vehicleRepository.deleteById(id);
    }

    @CacheEvict(value = {"avgConsumption", "totalExpenses"}, key = "#vehicleId")
    @Transactional
    public FuelLog addFuelLog(Long vehicleId, FuelLog log) {
        log.setId(null);
        Vehicle v = getVehicleById(vehicleId);
        log.setVehicle(v);

        if (log.getLogDate() == null) {
            throw new IllegalArgumentException("Дата заправки обов'язкова");
        }
        if (log.getLiters() <= 0 || log.getPricePerLiter() <= 0) {
            throw new IllegalArgumentException("Літри та ціна повинні бути більше нуля");
        }
        if (log.getOdometer() < v.getCurrentMileage()) {
            throw new IllegalArgumentException("Одометр не може бути меншим за поточний пробіг (" + v.getCurrentMileage() + " км)");
        }

        log.setTotalCost(Math.round(log.getLiters() * log.getPricePerLiter() * 100.0) / 100.0);

        if (log.getOdometer() > v.getCurrentMileage()) {
            v.setCurrentMileage(log.getOdometer());
            vehicleRepository.save(v);
        }

        return fuelLogRepository.save(log);
    }

    @CacheEvict(value = {"avgConsumption", "totalExpenses"}, key = "#vehicleId")
    @Transactional
    public Expense addExpense(Long vehicleId, Expense expense) {
        if (expense.getAmount() <= 0) {
            throw new IllegalArgumentException("Сума витрати повинна бути більше нуля");
        }
        if (expense.getExpenseDate() == null) {
            throw new IllegalArgumentException("Дата витрати обов'язкова");
        }
        Vehicle v = getVehicleById(vehicleId);
        expense.setVehicle(v);
        return expenseRepository.save(expense);
    }

    @Transactional
    public MaintenancePlan addMaintenancePlan(Long vehicleId, MaintenancePlan plan) {
        if (plan.getTaskName() == null || plan.getTaskName().isBlank()) {
            throw new IllegalArgumentException("Назва роботи обов'язкова");
        }
        Vehicle v = getVehicleById(vehicleId);
        plan.setVehicle(v);
        return maintenancePlanRepository.save(plan);
    }

    public List<FuelLog> getFuelLogs(Long vehicleId) {
        return fuelLogRepository.findByVehicleIdOrderByOdometerAsc(vehicleId);
    }

    public List<Expense> getExpenses(Long vehicleId) {
        return expenseRepository.findByVehicleIdOrderByExpenseDateDesc(vehicleId);
    }

    public List<MaintenancePlan> getPlans(Long vehicleId) {
        return maintenancePlanRepository.findByVehicleId(vehicleId);
    }

    /** Середня витрата пального л/100 км. */
    @Cacheable(value = "avgConsumption", key = "#vehicleId")
    public double calculateAverageConsumption(Long vehicleId) {
        List<FuelLog> logs = getFuelLogs(vehicleId);
        List<FuelLog> full = logs.stream()
                .filter(FuelLog::isFullTank)
                .sorted(Comparator.comparingInt(FuelLog::getOdometer))
                .toList();
        if (full.size() < 2) return 0.0;

        double totalLiters = 0.0;
        int totalKm = 0;
        for (int i = 1; i < full.size(); i++) {
            totalLiters += full.get(i).getLiters();
            totalKm += full.get(i).getOdometer() - full.get(i - 1).getOdometer();
        }
        if (totalKm <= 0) return 0.0;
        return Math.round((totalLiters / totalKm) * 100.0 * 100.0) / 100.0;
    }

    /** Оцінка залишку пального. */
    public Map<String, Object> estimateFuel(Long vehicleId, int currentOdometer) {
        List<FuelLog> logs = getFuelLogs(vehicleId);

        FuelLog lastFull = logs.stream()
                .filter(FuelLog::isFullTank)
                .reduce((a, b) -> b)
                .orElse(null);

        Map<String, Object> result = new LinkedHashMap<>();

        if (lastFull == null) {
            result.put("error", "Немає заправок з повним баком");
            return result;
        }

        double avg = calculateAverageConsumption(vehicleId);
        if (avg <= 0) {
            result.put("error", "Недостатньо даних для розрахунку");
            return result;
        }

        int kmSinceFull = currentOdometer - lastFull.getOdometer();
        if (kmSinceFull < 0) {
            result.put("error", "Одометр не може бути меншим за " + lastFull.getOdometer());
            return result;
        }

        double usedLiters = kmSinceFull / 100.0 * avg;
        double remainingLiters = lastFull.getLiters() - usedLiters;
        double remainingKm = remainingLiters / avg * 100;

        result.put("lastFullOdometer", lastFull.getOdometer());
        result.put("lastFullLiters", lastFull.getLiters());
        result.put("currentOdometer", currentOdometer);
        result.put("kmSinceFull", kmSinceFull);
        result.put("usedLiters", Math.round(usedLiters * 100.0) / 100.0);
        result.put("remainingLiters", Math.round(remainingLiters * 100.0) / 100.0);
        result.put("remainingKm", Math.round(remainingKm));
        result.put("avgConsumption", avg);

        return result;
    }

    /** Залишок км до ТО. */
    public int getRemainingKm(MaintenancePlan p, Vehicle v) {
        return (p.getLastDoneKm() + p.getIntervalKm()) - v.getCurrentMileage();
    }

    /** Залишок днів до ТО. */
    public long getDaysLeft(MaintenancePlan p) {
        if (p.getLastDoneDate() == null) {
            return 999;
        }
        LocalDate next = p.getLastDoneDate().plusMonths(p.getIntervalMonths());
        return ChronoUnit.DAYS.between(LocalDate.now(), next);
    }

    /** Статус ТО. */
    public String getStatusLabel(MaintenancePlan p, Vehicle v) {
        int km = getRemainingKm(p, v);
        long days = getDaysLeft(p);
        if (km <= 0 || days <= 0) return "ПРОСТРОЧЕНО";
        if (km <= 1000 || days <= 14) return "НАБЛИЖАЄТЬСЯ ТО";
        return "НОРМА";
    }

    @Cacheable(value = "totalExpenses", key = "#vehicleId")
    public double getTotalExpenses(Long vehicleId) {
        double fuel = getFuelLogs(vehicleId).stream().mapToDouble(FuelLog::getTotalCost).sum();
        double exp = getExpenses(vehicleId).stream().mapToDouble(Expense::getAmount).sum();
        return Math.round((fuel + exp) * 100.0) / 100.0;
    }
}
