package com.autoservice.controller;

import com.autoservice.model.*;
import com.autoservice.service.AutoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class MainController {

    private final AutoService autoService;

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("vehicles", autoService.getAllVehicles());
        return "index";
    }

    @PostMapping("/vehicles/create")
    public String createVehicle(@ModelAttribute Vehicle vehicle) {
        autoService.addVehicle(vehicle);
        return "redirect:/";
    }

    @GetMapping("/vehicle/{id}")
    public String vehicleInfo(@PathVariable Long id, Model model) {
        Vehicle v = autoService.getVehicleById(id);
        model.addAttribute("vehicle", v);
        model.addAttribute("fuelLogs", autoService.getFuelLogs(id));
        model.addAttribute("expenses", autoService.getExpenses(id));
        model.addAttribute("plans", autoService.getPlans(id));
        model.addAttribute("avgConsumption", autoService.calculateAverageConsumption(id));
        model.addAttribute("totalExpenses", autoService.getTotalExpenses(id));
        model.addAttribute("service", autoService);
        return "vehicle-info";
    }

    @PostMapping("/vehicle/{id}/fuel")
    public String addFuel(@PathVariable Long id, @ModelAttribute FuelLog log) {
        System.out.println("FUEL_RECEIVED fullTank=" + log.isFullTank()
                + " odometer=" + log.getOdometer()
                + " liters=" + log.getLiters());
        autoService.addFuelLog(id, log);
        return "redirect:/vehicle/" + id;
    }

    @PostMapping("/vehicle/{id}/expense")
    public String addExpense(@PathVariable Long id, @ModelAttribute Expense expense) {
        autoService.addExpense(id, expense);
        return "redirect:/vehicle/" + id;
    }

    @PostMapping("/vehicle/{id}/plan")
    public String addPlan(@PathVariable Long id, @ModelAttribute MaintenancePlan plan) {
        autoService.addMaintenancePlan(id, plan);
        return "redirect:/vehicle/" + id;
    }
}