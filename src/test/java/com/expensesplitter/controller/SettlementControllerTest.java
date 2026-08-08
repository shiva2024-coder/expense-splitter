package com.expensesplitter.controller;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.SettlementResponse;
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
        when(balanceService.getBalances(1L)).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("30.00"))
        ));

        mockMvc.perform(get("/api/groups/1/balances"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].memberName").value("Alice"));
    }

    @Test
    void getBalances_groupNotFound_returns404() throws Exception {
        when(balanceService.getBalances(999L))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        mockMvc.perform(get("/api/groups/999/balances"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSettlements_returns200() throws Exception {
        when(debtSimplificationService.simplifyDebts(1L)).thenReturn(List.of(
                new SettlementResponse(2L, "Bob", 1L, "Alice", new BigDecimal("30.00"))
        ));

        mockMvc.perform(get("/api/groups/1/settlements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].toMemberName").value("Alice"));
    }

    @Test
    void getSettlements_groupNotFound_returns404() throws Exception {
        when(debtSimplificationService.simplifyDebts(999L))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        mockMvc.perform(get("/api/groups/999/settlements"))
                .andExpect(status().isNotFound());
    }
}
