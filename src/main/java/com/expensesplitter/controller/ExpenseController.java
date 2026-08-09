package com.expensesplitter.controller;

import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.service.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

/**
 * REST endpoints for shared expenses within a group.
 * <p>
 * An expense records who paid, how much was spent, and how the cost is split
 * among members. Supported split types include equal splits and custom amounts.
 */
@RestController
@RequestMapping("/api/groups/{groupId}/expenses")
@Tag(
        name = "Expenses",
        description = "Record and review shared costs in a group. Each expense captures "
                + "the payer, total amount, split type, and per-member shares."
)
public class ExpenseController {

    private final ExpenseService expenseService;

    /**
     * Creates the controller with the expense service dependency.
     *
     * @param expenseService handles expense business logic
     */
    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    /**
     * Records a new expense in the given group.
     *
     * @param groupId identifier of the group the expense belongs to
     * @param request expense details including payer, amount, split type, and shares
     * @return the created expense with generated splits
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Record an expense",
            description = "Creates a shared expense for a group. Specify the payer, total amount, "
                    + "ISO 4217 currency code, and how the cost should be split. Balances are "
                    + "derived from recorded expenses and can later be settled in another currency."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Expense recorded successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request or split validation failed"),
            @ApiResponse(responseCode = "404", description = "Group or referenced member not found")
    })
    public ExpenseResponse createExpense(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId,
            @Valid @RequestBody CreateExpenseRequest request) {
        return expenseService.createExpense(groupId, request);
    }

    /**
     * Lists all expenses recorded in the given group.
     *
     * @param groupId identifier of the group whose expenses should be returned
     * @return expenses belonging to the group
     */
    @GetMapping
    @Operation(
            summary = "List expenses",
            description = "Returns every expense recorded in the specified group, including "
                    + "payer, amount, split type, and member shares."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expenses retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public List<ExpenseResponse> getExpenses(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId) {
        return expenseService.getExpenses(groupId);
    }

    /**
     * Returns one expense by id within the given group.
     *
     * @param groupId   identifier of the group the expense belongs to
     * @param expenseId identifier of the expense to retrieve
     * @return expense details including splits
     */
    @GetMapping("/{expenseId}")
    @Operation(
            summary = "Get an expense",
            description = "Returns a single expense scoped to the specified group. The expense "
                    + "must belong to the group in the path."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expense found"),
            @ApiResponse(responseCode = "404", description = "Group or expense not found")
    })
    public ExpenseResponse getExpense(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId,
            @Parameter(description = "Unique identifier of the expense", example = "10")
            @PathVariable Long expenseId) {
        return expenseService.getExpense(groupId, expenseId);
    }
}
