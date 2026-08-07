package com.expensesplitter.controller;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.SettlementResponse;
import com.expensesplitter.service.BalanceService;
import com.expensesplitter.service.DebtSimplificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}")
@Tag(name = "Balances & Settlements", description = "View balances and simplified settlements")
public class SettlementController {

    private final BalanceService balanceService;
    private final DebtSimplificationService debtSimplificationService;

    public SettlementController(BalanceService balanceService,
                                DebtSimplificationService debtSimplificationService) {
        this.balanceService = balanceService;
        this.debtSimplificationService = debtSimplificationService;
    }

    @GetMapping("/balances")
    @Operation(summary = "Get net balance for each member (positive = owed money, negative = owes money)")
    public List<BalanceResponse> getBalances(@PathVariable Long groupId) {
        return balanceService.getBalances(groupId);
    }

    @GetMapping("/settlements")
    @Operation(summary = "Get simplified settlement transactions to clear all debts")
    public List<SettlementResponse> getSettlements(@PathVariable Long groupId) {
        return debtSimplificationService.simplifyDebts(groupId);
    }
}
