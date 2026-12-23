package com.autoservice.repository;

import com.autoservice.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByVehicleIdOrderByExpenseDateDesc(Long vehicleId);
}