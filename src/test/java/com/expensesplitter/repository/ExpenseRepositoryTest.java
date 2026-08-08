package com.expensesplitter.repository;

import com.expensesplitter.model.Expense;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.model.SplitType;
import com.expensesplitter.support.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExpenseRepositoryTest extends AbstractRepositoryTest {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Group groupA;
    private Group groupB;
    private Member alice;
    private Member bob;
    private Expense expenseInA;

    @BeforeEach
    void setUp() {
        groupA = entityManager.persist(TestDataFactory.group("Group A"));
        groupB = entityManager.persist(TestDataFactory.group("Group B"));
        alice = entityManager.persist(TestDataFactory.member(groupA, "Alice"));
        bob = entityManager.persist(TestDataFactory.member(groupA, "Bob"));
        Member charlie = entityManager.persist(TestDataFactory.member(groupB, "Charlie"));

        expenseInA = TestDataFactory.expense(groupA, alice, "Dinner", "100.00", SplitType.CUSTOM);
        TestDataFactory.split(expenseInA, bob, "100.00");
        expenseInA = entityManager.persist(expenseInA);

        Expense expenseInB = TestDataFactory.expense(groupB, charlie, "Taxi", "50.00", SplitType.CUSTOM);
        TestDataFactory.split(expenseInB, charlie, "50.00");
        entityManager.persist(expenseInB);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void save_shouldPersistExpenseWithSplits() {
        Group group = entityManager.find(Group.class, groupA.getId());
        Member payer = entityManager.find(Member.class, alice.getId());
        Member beneficiary = entityManager.find(Member.class, bob.getId());

        Expense expense = TestDataFactory.expense(group, payer, "Lunch", "30.00", SplitType.CUSTOM);
        TestDataFactory.split(expense, beneficiary, "30.00");

        Expense saved = expenseRepository.save(expense);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getSplits()).hasSize(1);
    }

    @Test
    void findByGroupIdWithSplits_shouldLoadSplitsAndMembers() {
        List<Expense> expenses = expenseRepository.findByGroupIdWithSplits(groupA.getId());

        assertThat(expenses).hasSize(1);
        assertThat(expenses.get(0).getSplits()).hasSize(1);
        assertThat(expenses.get(0).getSplits().get(0).getMember().getName()).isEqualTo("Bob");
    }

    @Test
    void findByGroupIdWithSplits_shouldReturnOnlyExpensesInGroup() {
        List<Expense> expenses = expenseRepository.findByGroupIdWithSplits(groupA.getId());

        assertThat(expenses).hasSize(1);
        assertThat(expenses.get(0).getDescription()).isEqualTo("Dinner");
    }

    @Test
    void findByGroupIdWithSplits_shouldReturnEmptyForGroupWithNoExpenses() {
        assertThat(expenseRepository.findByGroupIdWithSplits(groupB.getId())).hasSize(1);
        Group emptyGroup = entityManager.persist(TestDataFactory.group("Empty"));
        entityManager.flush();

        assertThat(expenseRepository.findByGroupIdWithSplits(emptyGroup.getId())).isEmpty();
    }

    @Test
    void findByIdAndGroupIdWithDetails_shouldReturnExpenseWithPayerAndSplits() {
        var result = expenseRepository.findByIdAndGroupIdWithDetails(expenseInA.getId(), groupA.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getPayer().getName()).isEqualTo("Alice");
        assertThat(result.get().getSplits()).hasSize(1);
        assertThat(result.get().getSplits().get(0).getMember().getName()).isEqualTo("Bob");
    }

    @Test
    void findByIdAndGroupIdWithDetails_shouldReturnEmptyWhenExpenseInDifferentGroup() {
        assertThat(expenseRepository.findByIdAndGroupIdWithDetails(expenseInA.getId(), groupB.getId())).isEmpty();
    }

    @Test
    void findByIdAndGroupIdWithDetails_shouldReturnEmptyWhenExpenseNotFound() {
        assertThat(expenseRepository.findByIdAndGroupIdWithDetails(9999L, groupA.getId())).isEmpty();
    }
}
