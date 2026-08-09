package com.expensesplitter.service;

import com.expensesplitter.model.Group;
import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.SettlementResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DebtSimplificationServiceTest {

    @Mock
    private BalanceService balanceService;

    @Mock
    private GroupService groupService;

    @InjectMocks
    private DebtSimplificationService debtSimplificationService;

    @BeforeEach
    void setUp() {
        debtSimplificationService = new DebtSimplificationService(balanceService, groupService);
        Group group = new Group();
        group.setDefaultCurrency("INR");
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
    }

    @Test
    void simplifyDebts_shouldReduceCircularPaymentsToSingleTransaction() {
        when(balanceService.getBalances(eq(1L), eq("INR"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("30.00")),
                new BalanceResponse(2L, "Bob", BigDecimal.ZERO),
                new BalanceResponse(3L, "Charlie", new BigDecimal("-30.00"))
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L);

        assertThat(settlements).hasSize(1);
        assertThat(settlements.get(0).getFromMemberName()).isEqualTo("Charlie");
        assertThat(settlements.get(0).getToMemberName()).isEqualTo("Alice");
        assertThat(settlements.get(0).getAmount()).isEqualByComparingTo("30.00");
    }

    @Test
    void simplifyDebts_shouldReturnEmptyListWhenAllBalancesAreZero() {
        when(balanceService.getBalances(eq(1L), eq("INR"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", BigDecimal.ZERO),
                new BalanceResponse(2L, "Bob", BigDecimal.ZERO)
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L);

        assertThat(settlements).isEmpty();
    }

    @Test
    void simplifyDebts_shouldHandleMultipleCreditorsAndDebtors() {
        when(balanceService.getBalances(eq(1L), eq("INR"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("50.00")),
                new BalanceResponse(2L, "Bob", new BigDecimal("25.00")),
                new BalanceResponse(3L, "Charlie", new BigDecimal("-40.00")),
                new BalanceResponse(4L, "Diana", new BigDecimal("-35.00"))
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L);

        assertThat(settlements).hasSize(3);
        BigDecimal totalSettled = settlements.stream()
                .map(SettlementResponse::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(totalSettled).isEqualByComparingTo("75.00");
    }

    @Test
    void simplifyDebts_shouldIgnoreNearZeroBalances() {
        when(balanceService.getBalances(eq(1L), eq("INR"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("0.005")),
                new BalanceResponse(2L, "Bob", new BigDecimal("-0.005"))
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L);

        assertThat(settlements).isEmpty();
    }

    @Test
    void simplifyDebts_singleCreditorSingleDebtor() {
        when(balanceService.getBalances(eq(1L), eq("INR"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("50.00")),
                new BalanceResponse(2L, "Bob", new BigDecimal("-50.00"))
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L);

        assertThat(settlements).hasSize(1);
        assertThat(settlements.get(0).getFromMemberName()).isEqualTo("Bob");
        assertThat(settlements.get(0).getToMemberName()).isEqualTo("Alice");
        assertThat(settlements.get(0).getAmount()).isEqualByComparingTo("50.00");
    }

    @Test
    void simplifyDebts_shouldPropagateGroupNotFound() {
        when(balanceService.getBalances(eq(1L), eq("INR")))
                .thenThrow(new com.expensesplitter.exception.ResourceNotFoundException("Group not found"));

        assertThatThrownBy(() -> debtSimplificationService.simplifyDebts(1L))
                .isInstanceOf(com.expensesplitter.exception.ResourceNotFoundException.class);
    }

    @Test
    void simplifyDebts_totalSettlementAmountEqualsTotalDebt() {
        when(balanceService.getBalances(eq(1L), eq("INR"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("50.00")),
                new BalanceResponse(2L, "Bob", new BigDecimal("25.00")),
                new BalanceResponse(3L, "Charlie", new BigDecimal("-40.00")),
                new BalanceResponse(4L, "Diana", new BigDecimal("-35.00"))
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L);

        BigDecimal totalSettled = settlements.stream()
                .map(SettlementResponse::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(totalSettled).isEqualByComparingTo("75.00");
    }

    @Test
    void simplifyDebts_withExplicitCurrency_shouldPassCurrencyToBalanceService() {
        when(balanceService.getBalances(eq(1L), eq("THB"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", "THB", new BigDecimal("300.00"), Map.of()),
                new BalanceResponse(2L, "Bob", "THB", new BigDecimal("-300.00"), Map.of())
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L, "THB");

        assertThat(settlements).hasSize(1);
        assertThat(settlements.get(0).getCurrency()).isEqualTo("THB");
        assertThat(settlements.get(0).getAmount()).isEqualByComparingTo("300.00");
    }

    @Test
    void simplifyDebts_blankCurrency_shouldUseGroupDefault() {
        when(balanceService.getBalances(eq(1L), eq("INR"))).thenReturn(List.of(
                new BalanceResponse(1L, "Alice", new BigDecimal("50.00")),
                new BalanceResponse(2L, "Bob", new BigDecimal("-50.00"))
        ));

        List<SettlementResponse> settlements = debtSimplificationService.simplifyDebts(1L, "  ");

        assertThat(settlements).hasSize(1);
        assertThat(settlements.get(0).getCurrency()).isEqualTo("INR");
    }
}
