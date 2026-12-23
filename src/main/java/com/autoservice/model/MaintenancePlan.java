package com.autoservice.model;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "maintenance_plans")
@Data
public class MaintenancePlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String taskName;
    private int intervalKm;
    private int intervalMonths;
    private int lastDoneKm;
    private LocalDate lastDoneDate;

    @ManyToOne
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    public int getRemainingKm() {
        if (vehicle == null) return intervalKm;
        return (lastDoneKm + intervalKm) - vehicle.getCurrentMileage();
    }

    public String getStatusLabel() {
        int remKm = getRemainingKm();
        long daysLeft = (lastDoneDate != null)
                ? ChronoUnit.DAYS.between(LocalDate.now(), lastDoneDate.plusMonths(intervalMonths))
                : 999;
        if (remKm <= 0 || daysLeft <= 0) return "ПРОСТРОЧЕНО";
        if (remKm <= 1000 || daysLeft <= 14) return "НАБЛИЖАЄТЬСЯ ТО";
        return "НОРМА";
    }
}
