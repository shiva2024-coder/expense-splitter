package com.expensesplitter.service;

import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.dto.SplitShareRequest;
import com.expensesplitter.exception.BusinessValidationException;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.model.SplitType;
import com.expensesplitter.repository.ExpenseRepository;
import com.expensesplitter.transformer.EntityTransformer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private GroupService groupService;

    @Mock
    private MemberService memberService;

    @Mock
    private EntityTransformer entityTransformer;

    @Captor
    private ArgumentCaptor<Expense> expenseCaptor;

    private ExpenseService expenseService;

    private Group group;
    private Member alice;
    private Member bob;
    private Member charlie;

    @BeforeEach
    void setUp() {
        expenseService = new ExpenseService(expenseRepository, groupService, memberService, entityTransformer);

        group = new Group();
        group.setId(1L);

        alice = member(1L, "Alice");
        bob = member(2L, "Bob");
        charlie = member(3L, "Charlie");
    }

    @Test
    void createExpense_EQUAL_ALL_shouldSplitAmongAllMembers() {
        stubGroupAndMembers(List.of(alice, bob, charlie));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        stubSaveAndTransform();

        CreateExpenseRequest request = expenseRequest("Museum", "120.00", 1L, SplitType.EQUAL_ALL);
        expenseService.createExpense(1L, request);

        verify(expenseRepository).save(expenseCaptor.capture());
        Expense expense = expenseCaptor.getValue();
        assertThat(expense.getSplits()).hasSize(3);
        assertThat(expense.getSplits().get(0).getShareAmount()).isEqualByComparingTo("40.00");
        assertThat(expense.getSplits().get(1).getShareAmount()).isEqualByComparingTo("40.00");
        assertThat(expense.getSplits().get(2).getShareAmount()).isEqualByComparingTo("40.00");
    }

    @Test
    void createExpense_EQUAL_ALL_withUnevenAmount_shouldAssignRemainderToFirst() {
        stubGroupAndMembers(List.of(alice, bob, charlie));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        stubSaveAndTransform();

        CreateExpenseRequest request = expenseRequest("Tickets", "100.00", 1L, SplitType.EQUAL_ALL);
        expenseService.createExpense(1L, request);

        verify(expenseRepository).save(expenseCaptor.capture());
        Expense expense = expenseCaptor.getValue();
        assertThat(expense.getSplits().get(0).getShareAmount()).isEqualByComparingTo("33.34");
        assertThat(expense.getSplits().get(1).getShareAmount()).isEqualByComparingTo("33.33");
        assertThat(expense.getSplits().get(2).getShareAmount()).isEqualByComparingTo("33.33");
    }

    @Test
    void createExpense_EQUAL_SELECTED_shouldSplitAmongSelectedOnly() {
        stubGroupAndMembers(List.of(alice, bob, charlie));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bob);
        stubSaveAndTransform();

        CreateExpenseRequest request = expenseRequest("Dinner", "100.00", 1L, SplitType.EQUAL_SELECTED);
        SplitShareRequest share1 = new SplitShareRequest();
        share1.setMemberId(1L);
        SplitShareRequest share2 = new SplitShareRequest();
        share2.setMemberId(2L);
        request.setSplits(List.of(share1, share2));

        expenseService.createExpense(1L, request);

        verify(expenseRepository).save(expenseCaptor.capture());
        Expense expense = expenseCaptor.getValue();
        assertThat(expense.getSplits()).hasSize(2);
        assertThat(expense.getSplits().get(0).getShareAmount()).isEqualByComparingTo("50.00");
        assertThat(expense.getSplits().get(1).getShareAmount()).isEqualByComparingTo("50.00");
    }

    @Test
    void createExpense_CUSTOM_shouldUseExplicitShares() {
        stubGroupAndMembers(List.of(alice, bob));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bob);
        stubSaveAndTransform();

        CreateExpenseRequest request = expenseRequest("Gift", "75.00", 1L, SplitType.CUSTOM);
        SplitShareRequest share1 = new SplitShareRequest();
        share1.setMemberId(1L);
        share1.setShareAmount(new BigDecimal("25.00"));
        SplitShareRequest share2 = new SplitShareRequest();
        share2.setMemberId(2L);
        share2.setShareAmount(new BigDecimal("50.00"));
        request.setSplits(List.of(share1, share2));

        expenseService.createExpense(1L, request);

        verify(expenseRepository).save(expenseCaptor.capture());
        Expense expense = expenseCaptor.getValue();
        assertThat(expense.getSplits().get(0).getShareAmount()).isEqualByComparingTo("25.00");
        assertThat(expense.getSplits().get(1).getShareAmount()).isEqualByComparingTo("50.00");
    }

    @Test
    void getExpenses_shouldReturnAllGroupExpenses() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        Expense expense = new Expense();
        expense.setId(1L);
        when(expenseRepository.findByGroupIdWithSplits(1L)).thenReturn(List.of(expense, expense));
        when(entityTransformer.toExpenseResponses(List.of(expense, expense)))
                .thenReturn(List.of(new ExpenseResponse(), new ExpenseResponse()));

        assertThat(expenseService.getExpenses(1L)).hasSize(2);
    }

    @Test
    void getExpense_shouldReturnSingleExpense() {
        Expense expense = new Expense();
        expense.setId(5L);
        ExpenseResponse response = new ExpenseResponse();
        response.setId(5L);

        when(expenseRepository.findByIdAndGroupIdWithDetails(5L, 1L)).thenReturn(Optional.of(expense));
        when(entityTransformer.toExpenseResponse(expense)).thenReturn(response);

        ExpenseResponse result = expenseService.getExpense(1L, 5L);

        assertThat(result.getId()).isEqualTo(5L);
    }

    @Test
    void createExpense_shouldThrowWhenGroupNotFound() {
        when(groupService.findGroupOrThrow(1L))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        assertThatThrownBy(() -> expenseService.createExpense(1L, new CreateExpenseRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createExpense_shouldThrowWhenPayerNotFound() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.findMemberInGroupOrThrow(1L, 99L))
                .thenThrow(new ResourceNotFoundException("Member not found"));

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 99L, SplitType.EQUAL_ALL);

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createExpense_shouldThrowWhenGroupHasNoMembers() {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.getMembers(1L)).thenReturn(List.of());

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.EQUAL_ALL);

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("without members");
    }

    @Test
    void createExpense_EQUAL_SELECTED_emptySplits_shouldThrow() {
        stubGroupAndMembers(List.of(alice));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.EQUAL_SELECTED);
        request.setSplits(new ArrayList<>());

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("at least one participant");
    }

    @Test
    void createExpense_EQUAL_SELECTED_duplicateMember_shouldThrow() {
        stubGroupAndMembers(List.of(alice));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.EQUAL_SELECTED);
        SplitShareRequest share = new SplitShareRequest();
        share.setMemberId(1L);
        request.setSplits(List.of(share, share));

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Duplicate member");
    }

    @Test
    void createExpense_EQUAL_SELECTED_memberNotInGroup_shouldThrow() {
        stubGroupAndMembers(List.of(alice));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 99L))
                .thenThrow(new ResourceNotFoundException("Member not found"));

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.EQUAL_SELECTED);
        SplitShareRequest share = new SplitShareRequest();
        share.setMemberId(99L);
        request.setSplits(List.of(share));

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createExpense_CUSTOM_emptySplits_shouldThrow() {
        stubGroupAndMembers(List.of(alice));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.CUSTOM);
        request.setSplits(new ArrayList<>());

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("at least one share");
    }

    @Test
    void createExpense_CUSTOM_duplicateMember_shouldThrow() {
        stubGroupAndMembers(List.of(alice));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.CUSTOM);
        SplitShareRequest share = new SplitShareRequest();
        share.setMemberId(1L);
        share.setShareAmount(new BigDecimal("5.00"));
        request.setSplits(List.of(share, share));

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Duplicate member");
    }

    @Test
    void createExpense_CUSTOM_nullShareAmount_shouldThrow() {
        stubGroupAndMembers(List.of(alice));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.CUSTOM);
        SplitShareRequest share = new SplitShareRequest();
        share.setMemberId(1L);
        share.setShareAmount(null);
        request.setSplits(List.of(share));

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Share amount is required");
    }

    @Test
    void createExpense_CUSTOM_sharesDoNotSumToAmount_shouldThrow() {
        stubGroupAndMembers(List.of(alice, bob));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 2L)).thenReturn(bob);

        CreateExpenseRequest request = expenseRequest("Test", "100.00", 1L, SplitType.CUSTOM);
        SplitShareRequest share1 = new SplitShareRequest();
        share1.setMemberId(1L);
        share1.setShareAmount(new BigDecimal("40.00"));
        SplitShareRequest share2 = new SplitShareRequest();
        share2.setMemberId(2L);
        share2.setShareAmount(new BigDecimal("40.00"));
        request.setSplits(List.of(share1, share2));

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("must sum to expense amount");
    }

    @Test
    void createExpense_CUSTOM_memberNotInGroup_shouldThrow() {
        stubGroupAndMembers(List.of(alice));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        when(memberService.findMemberInGroupOrThrow(1L, 99L))
                .thenThrow(new ResourceNotFoundException("Member not found"));

        CreateExpenseRequest request = expenseRequest("Test", "10.00", 1L, SplitType.CUSTOM);
        SplitShareRequest share = new SplitShareRequest();
        share.setMemberId(99L);
        share.setShareAmount(new BigDecimal("10.00"));
        request.setSplits(List.of(share));

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getExpenses_shouldThrowWhenGroupNotFound() {
        when(groupService.findGroupOrThrow(1L))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        assertThatThrownBy(() -> expenseService.getExpenses(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getExpense_shouldThrowWhenExpenseNotInGroup() {
        when(expenseRepository.findByIdAndGroupIdWithDetails(5L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.getExpense(1L, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Expense not found");
    }

    @Test
    void createExpense_shouldNormalizeCurrencyCode() {
        stubGroupAndMembers(List.of(alice, bob));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);
        stubSaveAndTransform();

        CreateExpenseRequest request = expenseRequest("Dinner", "50.00", 1L, SplitType.EQUAL_ALL);
        request.setCurrency("usd");

        expenseService.createExpense(1L, request);

        verify(expenseRepository).save(expenseCaptor.capture());
        assertThat(expenseCaptor.getValue().getCurrency()).isEqualTo("USD");
    }

    @Test
    void createExpense_invalidCurrency_shouldThrow() {
        stubGroupAndMembers(List.of(alice, bob));
        when(memberService.findMemberInGroupOrThrow(1L, 1L)).thenReturn(alice);

        CreateExpenseRequest request = expenseRequest("Dinner", "50.00", 1L, SplitType.EQUAL_ALL);
        request.setCurrency("ZZZ");

        assertThatThrownBy(() -> expenseService.createExpense(1L, request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Invalid currency code");
    }

    private void stubGroupAndMembers(List<Member> members) {
        when(groupService.findGroupOrThrow(1L)).thenReturn(group);
        List<MemberResponse> memberResponses = members.stream()
                .map(m -> new MemberResponse(m.getId(), m.getName()))
                .toList();
        when(memberService.getMembers(1L)).thenReturn(memberResponses);
        for (Member member : members) {
            when(memberService.findMemberInGroupOrThrow(1L, member.getId())).thenReturn(member);
        }
    }

    private void stubSaveAndTransform() {
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(entityTransformer.toExpenseResponse(any(Expense.class))).thenReturn(new ExpenseResponse());
    }

    private Member member(Long id, String name) {
        Member member = new Member();
        member.setId(id);
        member.setName(name);
        member.setGroup(group);
        return member;
    }

    private CreateExpenseRequest expenseRequest(String description, String amount, Long payerId, SplitType splitType) {
        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription(description);
        request.setAmount(new BigDecimal(amount));
        request.setPayerId(payerId);
        request.setSplitType(splitType);
        request.setCurrency("INR");
        return request;
    }
}
