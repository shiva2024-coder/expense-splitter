package com.expensesplitter.transformer;

import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.dto.GroupResponse;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.ExpenseSplit;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.model.SplitType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EntityTransformerTest {

    private EntityTransformer entityTransformer;

    @BeforeEach
    void setUp() {
        entityTransformer = new EntityTransformer();
    }

    @Test
    void toGroupResponse_mapsAllFields() {
        Group group = new Group();
        group.setId(1L);
        group.setName("Trip");
        group.setDescription("Vacation");
        group.setDefaultCurrency("THB");
        group.setCreatedAt(Instant.parse("2024-01-01T00:00:00Z"));

        Member member = new Member();
        member.setGroup(group);
        group.getMembers().add(member);

        Expense expense = new Expense();
        expense.setGroup(group);
        group.getExpenses().add(expense);

        GroupResponse response = entityTransformer.toGroupResponse(group);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("Trip");
        assertThat(response.getDescription()).isEqualTo("Vacation");
        assertThat(response.getDefaultCurrency()).isEqualTo("THB");
        assertThat(response.getCreatedAt()).isEqualTo(Instant.parse("2024-01-01T00:00:00Z"));
        assertThat(response.getMemberCount()).isEqualTo(1);
        assertThat(response.getExpenseCount()).isEqualTo(1);
    }

    @Test
    void toMemberResponse_mapsIdAndName() {
        Member member = new Member();
        member.setId(5L);
        member.setName("Alice");

        MemberResponse response = entityTransformer.toMemberResponse(member);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getName()).isEqualTo("Alice");
    }

    @Test
    void toExpenseResponse_mapsSplitsAndPayer() {
        Group group = new Group();
        group.setId(1L);

        Member payer = new Member();
        payer.setId(1L);
        payer.setName("Alice");
        payer.setGroup(group);

        Member beneficiary = new Member();
        beneficiary.setId(2L);
        beneficiary.setName("Bob");
        beneficiary.setGroup(group);

        Expense expense = new Expense();
        expense.setId(10L);
        expense.setDescription("Dinner");
        expense.setAmount(new BigDecimal("100.00"));
        expense.setCurrency("THB");
        expense.setSplitType(SplitType.CUSTOM);
        expense.setGroup(group);
        expense.setPayer(payer);
        expense.setCreatedAt(Instant.parse("2024-06-01T12:00:00Z"));

        ExpenseSplit split = new ExpenseSplit();
        split.setMember(beneficiary);
        split.setShareAmount(new BigDecimal("100.00"));
        split.setExpense(expense);
        expense.getSplits().add(split);

        ExpenseResponse response = entityTransformer.toExpenseResponse(expense);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getDescription()).isEqualTo("Dinner");
        assertThat(response.getAmount()).isEqualByComparingTo("100.00");
        assertThat(response.getCurrency()).isEqualTo("THB");
        assertThat(response.getSplitType()).isEqualTo(SplitType.CUSTOM);
        assertThat(response.getPayer().getName()).isEqualTo("Alice");
        assertThat(response.getCreatedAt()).isEqualTo(Instant.parse("2024-06-01T12:00:00Z"));
        assertThat(response.getSplits()).hasSize(1);
        assertThat(response.getSplits().get(0).getMemberName()).isEqualTo("Bob");
        assertThat(response.getSplits().get(0).getShareAmount()).isEqualByComparingTo("100.00");
    }

    @Test
    void toExpenseResponses_preservesOrder() {
        Expense first = new Expense();
        first.setId(1L);
        first.setPayer(new Member());
        first.getPayer().setId(1L);
        first.getPayer().setName("A");

        Expense second = new Expense();
        second.setId(2L);
        second.setPayer(new Member());
        second.getPayer().setId(2L);
        second.getPayer().setName("B");

        List<ExpenseResponse> responses = entityTransformer.toExpenseResponses(List.of(first, second));

        assertThat(responses).extracting(ExpenseResponse::getId).containsExactly(1L, 2L);
    }
}
