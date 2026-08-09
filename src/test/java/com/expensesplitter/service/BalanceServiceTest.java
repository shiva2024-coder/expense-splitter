package com.expensesplitter.service;

import com.expensesplitter.currency.ExchangeRateService;
import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.ExpenseSplit;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.model.SplitType;
import com.expensesplitter.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BalanceServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private GroupService groupService;

    @Mock
    private MemberService memberService;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private BalanceService balanceService;

    private Group group;
    private Member alice;
    private Member bob;
    private Member charlie;

    @BeforeEach
    void setUp() {
        balanceService = new BalanceService(expenseRepository, groupService, memberService, exchangeRateService);

        group = new Group();
        group.setId(1L);
        group.setName("Bangkok Trip");
        group.setDefaultCurrency("INR");

        alice = member(1L, "Alice");
        bob = member(2L, "Bob");
        charlie = member(3L, "Charlie");
    }

    @Test
    void getBalances_shouldCalculateNetBalancesFromExpenses() {
        stubIdentityConversion();
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.getMembers(1L)).thenReturn(List.of(
                new com.expensesplitter.dto.MemberResponse(1L, "Alice"),
                new com.expensesplitter.dto.MemberResponse(2L, "Bob"),
                new com.expensesplitter.dto.MemberResponse(3L, "Charlie")
        ));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bob);
        when(memberService.findMemberInGroupOrThrow(1L, 3L)).thenReturn(charlie);
        when(expenseRepository.findByGroupIdWithSplits(1L)).thenReturn(List.of(
                expense(alice, bob, "40.00"),
                expense(bob, charlie, "40.00"),
                expense(charlie, alice, "10.00")
        ));

        List<BalanceResponse> balances = balanceService.getBalances(1L);

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("30.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("0.00");
        assertThat(findBalance(balances, "Charlie")).isEqualByComparingTo("-30.00");
    }

    @Test
    void getBalances_shouldReturnZeroForAllMembersWithNoExpenses() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.getMembers(1L)).thenReturn(List.of(
                new com.expensesplitter.dto.MemberResponse(1L, "Alice"),
                new com.expensesplitter.dto.MemberResponse(2L, "Bob")
        ));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bob);
        when(expenseRepository.findByGroupIdWithSplits(1L)).thenReturn(List.of());

        List<BalanceResponse> balances = balanceService.getBalances(1L);

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("0.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("0.00");
    }

    @Test
    void getBalances_shouldThrowWhenGroupNotFound() {
        when(groupService.findGroupOrThrow(1L))
                .thenThrow(new com.expensesplitter.exception.ResourceNotFoundException("Group not found"));

        assertThatThrownBy(() -> balanceService.getBalances(1L))
                .isInstanceOf(com.expensesplitter.exception.ResourceNotFoundException.class);
    }

    @Test
    void getBalances_payerAlsoInSplit_shouldNetCorrectly() {
        stubIdentityConversion();
        Member bobMember = member(2L, "Bob");
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.getMembers(1L)).thenReturn(List.of(
                new com.expensesplitter.dto.MemberResponse(1L, "Alice"),
                new com.expensesplitter.dto.MemberResponse(2L, "Bob")
        ));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bobMember);

        Expense expense = new Expense();
        expense.setAmount(new BigDecimal("100.00"));
        expense.setCurrency("INR");
        expense.setGroup(group);
        expense.setPayer(alice);
        ExpenseSplit aliceSplit = new ExpenseSplit();
        aliceSplit.setExpense(expense);
        aliceSplit.setMember(alice);
        aliceSplit.setShareAmount(new BigDecimal("50.00"));
        ExpenseSplit bobSplit = new ExpenseSplit();
        bobSplit.setExpense(expense);
        bobSplit.setMember(bobMember);
        bobSplit.setShareAmount(new BigDecimal("50.00"));
        expense.getSplits().add(aliceSplit);
        expense.getSplits().add(bobSplit);

        when(expenseRepository.findByGroupIdWithSplits(1L)).thenReturn(List.of(expense));

        List<BalanceResponse> balances = balanceService.getBalances(1L);

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("50.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("-50.00");
    }

    @Test
    void getBalances_multipleExpenses_shouldAccumulate() {
        stubIdentityConversion();
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.getMembers(1L)).thenReturn(List.of(
                new com.expensesplitter.dto.MemberResponse(1L, "Alice"),
                new com.expensesplitter.dto.MemberResponse(2L, "Bob")
        ));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bob);
        when(expenseRepository.findByGroupIdWithSplits(1L)).thenReturn(List.of(
                expense(alice, bob, "20.00"),
                expense(bob, alice, "30.00")
        ));

        List<BalanceResponse> balances = balanceService.getBalances(1L);

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("-10.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("10.00");
    }

    @Test
    void getBalances_withExplicitSettlementCurrency_shouldConvert() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.getMembers(1L)).thenReturn(List.of(
                new com.expensesplitter.dto.MemberResponse(1L, "Alice"),
                new com.expensesplitter.dto.MemberResponse(2L, "Bob")
        ));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bob);
        when(expenseRepository.findByGroupIdWithSplits(1L)).thenReturn(List.of(
                expenseInCurrency(alice, bob, "100.00", "USD")
        ));
        when(exchangeRateService.convert(new BigDecimal("100.00"), "USD", "INR"))
                .thenReturn(new BigDecimal("8300.00"));
        when(exchangeRateService.convert(new BigDecimal("-100.00"), "USD", "INR"))
                .thenReturn(new BigDecimal("-8300.00"));

        List<BalanceResponse> balances = balanceService.getBalances(1L, "INR");

        BalanceResponse aliceBalance = balances.stream()
                .filter(balance -> balance.getMemberName().equals("Alice"))
                .findFirst()
                .orElseThrow();
        assertThat(aliceBalance.getCurrency()).isEqualTo("INR");
        assertThat(aliceBalance.getNetBalance()).isEqualByComparingTo("8300.00");
        assertThat(aliceBalance.getBalancesByCurrency()).containsEntry("USD", new BigDecimal("100.00"));
    }

    @Test
    void getBalances_blankSettlementCurrency_shouldUseGroupDefault() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.getMembers(1L)).thenReturn(List.of(
                new com.expensesplitter.dto.MemberResponse(1L, "Alice")
        ));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(expenseRepository.findByGroupIdWithSplits(1L)).thenReturn(List.of());

        List<BalanceResponse> balances = balanceService.getBalances(1L, "   ");

        assertThat(balances.get(0).getCurrency()).isEqualTo("INR");
    }

    @Test
    void getBalances_invalidSettlementCurrency_shouldThrow() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);

        assertThatThrownBy(() -> balanceService.getBalances(1L, "ZZZ"))
                .isInstanceOf(com.expensesplitter.exception.BusinessValidationException.class)
                .hasMessageContaining("Invalid currency code");
    }

    private BigDecimal findBalance(List<BalanceResponse> balances, String name) {
        return balances.stream()
                .filter(balance -> balance.getMemberName().equals(name))
                .findFirst()
                .orElseThrow()
                .getNetBalance();
    }

    private void stubIdentityConversion() {
        when(exchangeRateService.convert(any(BigDecimal.class), anyString(), anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Member member(Long id, String name) {
        Member member = new Member();
        member.setId(id);
        member.setName(name);
        member.setGroup(group);
        return member;
    }

    private Expense expense(Member payer, Member beneficiary, String amount) {
        Expense expense = new Expense();
        expense.setDescription("Transfer");
        expense.setAmount(new BigDecimal(amount));
        expense.setCurrency("INR");
        expense.setSplitType(SplitType.CUSTOM);
        expense.setGroup(group);
        expense.setPayer(payer);

        ExpenseSplit split = new ExpenseSplit();
        split.setExpense(expense);
        split.setMember(beneficiary);
        split.setShareAmount(new BigDecimal(amount));
        expense.getSplits().add(split);

        return expense;
    }

    private Expense expenseInCurrency(Member payer, Member beneficiary, String amount, String currency) {
        Expense expense = expense(payer, beneficiary, amount);
        expense.setCurrency(currency);
        return expense;
    }
}
