package com.expensesplitter.controller;

import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.exception.BusinessValidationException;
import com.expensesplitter.exception.GlobalExceptionHandler;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.model.SplitType;
import com.expensesplitter.service.ExpenseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpenseController.class)
@Import(GlobalExceptionHandler.class)
class ExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ExpenseService expenseService;

    @Test
    void createExpense_EQUAL_ALL_returns201() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();

        ExpenseResponse response = new ExpenseResponse();
        response.setId(1L);
        response.setDescription("Dinner");
        response.setAmount(new BigDecimal("120.00"));
        response.setPayer(new MemberResponse(1L, "Alice"));

        when(expenseService.createExpense(eq(1L), org.mockito.ArgumentMatchers.any(CreateExpenseRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Dinner"));
    }

    @Test
    void createExpense_missingAmount_returns400() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();
        request.setAmount(null);

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_zeroAmount_returns400() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();
        request.setAmount(new BigDecimal("0.00"));

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_missingPayerId_returns400() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();
        request.setPayerId(null);

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_memberNotFound_returns404() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();

        when(expenseService.createExpense(eq(1L), org.mockito.ArgumentMatchers.any(CreateExpenseRequest.class)))
                .thenThrow(new ResourceNotFoundException("Member not found"));

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createExpense_splitValidationFails_returns400() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();

        when(expenseService.createExpense(eq(1L), org.mockito.ArgumentMatchers.any(CreateExpenseRequest.class)))
                .thenThrow(new BusinessValidationException("Custom split amounts must sum to expense amount"));

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_missingCurrency_returns400() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();
        request.setCurrency(null);

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_invalidCurrency_returns400() throws Exception {
        CreateExpenseRequest request = validExpenseRequest();
        request.setCurrency("ZZZ");

        when(expenseService.createExpense(eq(1L), org.mockito.ArgumentMatchers.any(CreateExpenseRequest.class)))
                .thenThrow(new BusinessValidationException("Invalid currency code: ZZZ"));

        mockMvc.perform(post("/api/groups/1/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getExpenses_returns200() throws Exception {
        ExpenseResponse response = new ExpenseResponse();
        response.setId(1L);

        when(expenseService.getExpenses(1L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/groups/1/expenses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getExpense_found_returns200() throws Exception {
        ExpenseResponse response = new ExpenseResponse();
        response.setId(5L);

        when(expenseService.getExpense(1L, 5L)).thenReturn(response);

        mockMvc.perform(get("/api/groups/1/expenses/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void getExpense_notFound_returns404() throws Exception {
        when(expenseService.getExpense(1L, 999L))
                .thenThrow(new ResourceNotFoundException("Expense not found"));

        mockMvc.perform(get("/api/groups/1/expenses/999"))
                .andExpect(status().isNotFound());
    }

    private CreateExpenseRequest validExpenseRequest() {
        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Dinner");
        request.setAmount(new BigDecimal("120.00"));
        request.setPayerId(1L);
        request.setSplitType(SplitType.EQUAL_ALL);
        request.setCurrency("INR");
        return request;
    }
}
