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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for derived financial views of a group.
 * <p>
 * These endpoints do not create or modify data. They calculate member balances from
 * recorded expenses and produce a simplified settlement plan to clear outstanding debts.
 */
@RestController
@RequestMapping("/api/groups/{groupId}")
@Tag(
        name = "Balances & Settlements",
        description = "Read-only financial summaries for a group. Balances show what each "
                + "member is owed or owes; settlements suggest the minimum payments needed "
                + "to settle up."
)
public class SettlementController {

    private final BalanceService balanceService;
    private final DebtSimplificationService debtSimplificationService;

    /**
     * Creates the controller with balance and settlement service dependencies.
     *
     * @param balanceService            calculates member net balances
     * @param debtSimplificationService generates simplified settlement plans
     */
    public SettlementController(BalanceService balanceService,
                                DebtSimplificationService debtSimplificationService) {
        this.balanceService = balanceService;
        this.debtSimplificationService = debtSimplificationService;
    }

    /**
     * Calculates the net balance for each member in the group.
     *
     * @param groupId identifier of the group whose balances should be calculated
     * @return one balance entry per member
     */
    @GetMapping("/balances")
    @Operation(
            summary = "Get member balances",
            description = "Calculates each member's net balance from all recorded expenses. "
                    + "A positive balance means the member is owed money; a negative balance "
                    + "means the member owes money to others."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Balances calculated successfully"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public List<BalanceResponse> getBalances(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId) {
        return balanceService.getBalances(groupId);
    }

    /**
     * Returns a simplified list of payments that would settle all debts in the group.
     *
     * @param groupId identifier of the group whose settlements should be calculated
     * @return minimum set of payment instructions from debtor to creditor
     */
    @GetMapping("/settlements")
    @Operation(
            summary = "Get settlement plan",
            description = "Generates a simplified payment plan that clears all member balances "
                    + "using the fewest transactions. Each settlement indicates who should pay "
                    + "whom and how much."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Settlement plan generated successfully"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public List<SettlementResponse> getSettlements(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId) {
        return debtSimplificationService.simplifyDebts(groupId);
    }
}
