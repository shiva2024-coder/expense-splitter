package com.expensesplitter.controller;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.SettlementResponse;
import com.expensesplitter.service.BalanceService;
import com.expensesplitter.service.DebtSimplificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for derived financial views of a group.
 * <p>
 * These endpoints do not create or modify data. They calculate member balances from
 * recorded expenses and produce a simplified settlement plan to clear outstanding debts.
 * Multi-currency expenses are converted into a settlement currency using live Frankfurter rates.
 */
@RestController
@RequestMapping("/api/groups/{groupId}")
@Tag(
        name = "Balances & Settlements",
        description = "Read-only financial summaries for a group. Balances show what each "
                + "member is owed or owes; settlements suggest the minimum payments needed "
                + "to settle up. Use the optional currency query parameter to settle in a "
                + "different currency than the group's default."
)
public class SettlementController {

    private final BalanceService balanceService;
    private final DebtSimplificationService debtSimplificationService;

    public SettlementController(BalanceService balanceService,
                                  DebtSimplificationService debtSimplificationService) {
        this.balanceService = balanceService;
        this.debtSimplificationService = debtSimplificationService;
    }

    @GetMapping("/balances")
    @Operation(
            summary = "Get member balances",
            description = "Calculates each member's net balance from all recorded expenses. "
                    + "Expenses recorded in different currencies are converted into the "
                    + "settlement currency using live Frankfurter exchange rates. "
                    + "The response also includes native per-currency balances."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Balances calculated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid currency code or exchange rate unavailable"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public List<BalanceResponse> getBalances(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId,
            @Parameter(description = "ISO 4217 settlement currency (defaults to the group's default currency)",
                    example = "INR")
            @RequestParam(required = false) String currency) {
        return balanceService.getBalances(groupId, currency);
    }

    @GetMapping("/settlements")
    @Operation(
            summary = "Get settlement plan",
            description = "Generates a simplified payment plan that clears all member balances "
                    + "using the fewest transactions. Balances are converted into the requested "
                    + "settlement currency before debt simplification."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Settlement plan generated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid currency code or exchange rate unavailable"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public List<SettlementResponse> getSettlements(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId,
            @Parameter(description = "ISO 4217 settlement currency (defaults to the group's default currency)",
                    example = "THB")
            @RequestParam(required = false) String currency) {
        return debtSimplificationService.simplifyDebts(groupId, currency);
    }
}
