package com.autoservice.controller;

import com.autoservice.model.*;
import com.autoservice.service.AutoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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
}
