package com.expensesplitter.controller;

import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.service.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
@Tag(name = "Expenses", description = "Manage group expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Record a new expense")
    public ExpenseResponse createExpense(@PathVariable Long groupId,
                                         @Valid @RequestBody CreateExpenseRequest request) {
        return expenseService.createExpense(groupId, request);
    }

    @GetMapping
    @Operation(summary = "List all expenses in a group")
    public List<ExpenseResponse> getExpenses(@PathVariable Long groupId) {
        return expenseService.getExpenses(groupId);
    }

    @GetMapping("/{expenseId}")
    @Operation(summary = "Get expense details")
    public ExpenseResponse getExpense(@PathVariable Long groupId, @PathVariable Long expenseId) {
        return expenseService.getExpense(groupId, expenseId);
    }
}
