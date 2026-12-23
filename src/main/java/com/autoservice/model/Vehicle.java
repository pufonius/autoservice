package com.autoservice.model;
import jakarta.persistence.*;
import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "vehicles")
@Data
public class Vehicle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String brandModel;
    private String plateNumber;
    private int manufactureYear;
    private String fuelType;
    private int currentMileage;

    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL)
    private List<FuelLog> fuelLogs = new ArrayList<>();

    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL)
    private List<Expense> expenses = new ArrayList<>();

    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL)
    private List<MaintenancePlan> maintenancePlans = new ArrayList<>();
}
