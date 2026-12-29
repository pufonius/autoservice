package com.autoservice.controller;

import com.autoservice.model.*;
import com.autoservice.service.AutoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    public String createVehicle(@ModelAttribute Vehicle vehicle, RedirectAttributes redirectAttributes) {
        try {
            autoService.addVehicle(vehicle);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    @PostMapping("/vehicle/{id}/delete")
    public String deleteVehicle(@PathVariable Long id) {
        autoService.deleteVehicle(id);
        return "redirect:/";
    }

    @GetMapping("/vehicle/{id}")
    public String vehicleInfo(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Vehicle v = autoService.getVehicleById(id);
            model.addAttribute("vehicle", v);
            model.addAttribute("fuelLogs", autoService.getFuelLogs(id));
            model.addAttribute("expenses", autoService.getExpenses(id));
            model.addAttribute("plans", autoService.getPlans(id));
            model.addAttribute("avgConsumption", autoService.calculateAverageConsumption(id));
            model.addAttribute("totalExpenses", autoService.getTotalExpenses(id));
            model.addAttribute("service", autoService);

            Map<String, Double> categoryTotals = new LinkedHashMap<>();
            double fuelTotal = autoService.getFuelLogs(id).stream()
                    .mapToDouble(FuelLog::getTotalCost).sum();
            if (fuelTotal > 0) {
                categoryTotals.put("Паливо", Math.round(fuelTotal * 100.0) / 100.0);
            }
            autoService.getExpenses(id).forEach(e -> {
                categoryTotals.merge(e.getCategory(),
                        Math.round(e.getAmount() * 100.0) / 100.0, Double::sum);
            });
            model.addAttribute("categoryLabels", new ArrayList<>(categoryTotals.keySet()));
            model.addAttribute("categoryValues", new ArrayList<>(categoryTotals.values()));

            List<FuelLog> logs = autoService.getFuelLogs(id);
            List<String> consumptionLabels = new ArrayList<>();
            List<Double> consumptionValues = new ArrayList<>();
            Double prevOdo = null;
            for (FuelLog log : logs) {
                if (log.isFullTank()) {
                    if (prevOdo != null) {
                        int km = log.getOdometer() - prevOdo.intValue();
                        if (km > 0) {
                            double value = Math.round((log.getLiters() / km) * 100.0 * 100.0) / 100.0;
                            consumptionLabels.add(String.valueOf(log.getOdometer()));
                            consumptionValues.add(value);
                        }
                    }
                    prevOdo = (double) log.getOdometer();
                }
            }
            model.addAttribute("consumptionLabels", consumptionLabels);
            model.addAttribute("consumptionValues", consumptionValues);

            return "vehicle-info";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
    }

    @PostMapping("/vehicle/{id}/fuel")
    public String addFuel(@PathVariable Long id, @ModelAttribute FuelLog log, RedirectAttributes redirectAttributes) {
        try {
            autoService.addFuelLog(id, log);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vehicle/" + id;
    }

    @PostMapping("/vehicle/{id}/expense")
    public String addExpense(@PathVariable Long id, @ModelAttribute Expense expense, RedirectAttributes redirectAttributes) {
        try {
            autoService.addExpense(id, expense);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vehicle/" + id;
    }

    @PostMapping("/vehicle/{id}/plan")
    public String addPlan(@PathVariable Long id, @ModelAttribute MaintenancePlan plan, RedirectAttributes redirectAttributes) {
        try {
            autoService.addMaintenancePlan(id, plan);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/vehicle/" + id;
    }

    @PostMapping("/vehicle/{id}/estimate")
    public String estimateFuel(@PathVariable Long id,
                               @RequestParam int currentOdometer,
                               RedirectAttributes redirectAttributes) {
        Map<String, Object> result = autoService.estimateFuel(id, currentOdometer);
        redirectAttributes.addFlashAttribute("estimate", result);
        return "redirect:/vehicle/" + id;
    }
}
