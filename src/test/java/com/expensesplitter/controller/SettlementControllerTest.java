package com.expensesplitter.controller;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.SettlementResponse;
import com.expensesplitter.exception.BusinessValidationException;
import com.expensesplitter.exception.GlobalExceptionHandler;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.service.BalanceService;
import com.expensesplitter.service.DebtSimplificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SettlementController.class)
@Import(GlobalExceptionHandler.class)
class SettlementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BalanceService balanceService;

    @MockBean
    private DebtSimplificationService debtSimplificationService;

    @Test
    void getBalances_returns200() throws Exception {
        when(balanceService.getBalances(eq(1L), isNull())).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("30.00"))
        ));

        mockMvc.perform(get("/api/groups/1/balances"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].memberName").value("Alice"));
    }

    @Test
    void getBalances_groupNotFound_returns404() throws Exception {
        when(balanceService.getBalances(eq(999L), isNull()))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        mockMvc.perform(get("/api/groups/999/balances"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSettlements_returns200() throws Exception {
        when(debtSimplificationService.simplifyDebts(eq(1L), isNull())).thenReturn(List.of(
                new SettlementResponse(2L, "Bob", 1L, "Alice", new BigDecimal("30.00"))
        ));

        mockMvc.perform(get("/api/groups/1/settlements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].toMemberName").value("Alice"));
    }

    @Test
    void getSettlements_groupNotFound_returns404() throws Exception {
        when(debtSimplificationService.simplifyDebts(eq(999L), isNull()))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        mockMvc.perform(get("/api/groups/999/settlements"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getBalances_withCurrencyParam_returns200() throws Exception {
        when(balanceService.getBalances(eq(1L), eq("THB"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", "THB", new BigDecimal("300.00"),
                        java.util.Map.of("USD", new BigDecimal("100.00")))
        ));

        mockMvc.perform(get("/api/groups/1/balances").param("currency", "THB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currency").value("THB"))
                .andExpect(jsonPath("$[0].balancesByCurrency.USD").value(100.00));
    }

    @Test
    void getBalances_invalidCurrency_returns400() throws Exception {
        when(balanceService.getBalances(eq(1L), eq("ZZZ")))
                .thenThrow(new BusinessValidationException("Invalid currency code: ZZZ"));

        mockMvc.perform(get("/api/groups/1/balances").param("currency", "ZZZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", org.hamcrest.Matchers.containsString("Invalid currency code")));
    }

    @Test
    void getSettlements_withCurrencyParam_returns200() throws Exception {
        when(debtSimplificationService.simplifyDebts(eq(1L), eq("INR"))).thenReturn(List.of(
                new SettlementResponse(2L, "Bob", 1L, "Alice", new BigDecimal("300.00"), "INR")
        ));

        mockMvc.perform(get("/api/groups/1/settlements").param("currency", "INR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currency").value("INR"))
                .andExpect(jsonPath("$[0].amount").value(300.00));
    }
}
