package com.expensesplitter.repository;

import com.expensesplitter.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    @Query("SELECT e FROM Expense e LEFT JOIN FETCH e.splits s LEFT JOIN FETCH s.member WHERE e.group.id = :groupId")
    List<Expense> findByGroupIdWithSplits(@Param("groupId") Long groupId);

    @Query("SELECT e FROM Expense e LEFT JOIN FETCH e.splits s LEFT JOIN FETCH s.member LEFT JOIN FETCH e.payer WHERE e.id = :expenseId AND e.group.id = :groupId")
    Optional<Expense> findByIdAndGroupIdWithDetails(@Param("expenseId") Long expenseId, @Param("groupId") Long groupId);
}
