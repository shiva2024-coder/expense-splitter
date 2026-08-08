package com.expensesplitter.repository;

import com.expensesplitter.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Persistence layer for {@link Expense} entities.
 * <p>
 * Provides CRUD operations and fetch-optimized queries that load expenses
 * together with their splits, members, and payer to avoid N+1 queries
 * when building API responses or calculating balances.
 */
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /**
     * Loads all expenses for a group with splits and split members eagerly fetched.
     *
     * @param groupId identifier of the group whose expenses should be returned
     * @return expenses in the group with splits and member details loaded
     */
    @Query("SELECT e FROM Expense e LEFT JOIN FETCH e.splits s LEFT JOIN FETCH s.member WHERE e.group.id = :groupId")
    List<Expense> findByGroupIdWithSplits(@Param("groupId") Long groupId);

    /**
     * Loads a single expense scoped to a group with all related details fetched.
     *
     * @param expenseId identifier of the expense to retrieve
     * @param groupId   identifier of the group the expense must belong to
     * @return the expense with splits, members, and payer loaded, if found
     */
    @Query("SELECT e FROM Expense e LEFT JOIN FETCH e.splits s LEFT JOIN FETCH s.member LEFT JOIN FETCH e.payer WHERE e.id = :expenseId AND e.group.id = :groupId")
    Optional<Expense> findByIdAndGroupIdWithDetails(@Param("expenseId") Long expenseId, @Param("groupId") Long groupId);
}
