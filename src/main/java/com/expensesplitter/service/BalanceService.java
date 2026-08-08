package com.expensesplitter.service;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.ExpenseSplit;
import com.expensesplitter.model.Member;
import com.expensesplitter.repository.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for calculating member net balances within a group.
 * <p>
 * Derives balances from all recorded expenses: each payer is credited the full
 * expense amount, and each split participant is debited their share. A positive
 * balance means the member is owed money; a negative balance means they owe others.
 */
@Service
public class BalanceService {

    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;
    private final MemberService memberService;

    /**
     * Creates the service with required dependencies.
     *
     * @param expenseRepository persistence layer for expenses
     * @param groupService      used to validate group existence
     * @param memberService     used to load group members
     */
    public BalanceService(ExpenseRepository expenseRepository,
                          GroupService groupService,
                          MemberService memberService) {
        this.expenseRepository = expenseRepository;
        this.groupService = groupService;
        this.memberService = memberService;
    }

    /**
     * Calculates the net balance for each member in the group.
     *
     * @param groupId identifier of the group whose balances should be calculated
     * @return one balance entry per member with their net amount
     * @throws ResourceNotFoundException if the group does not exist
     */
    @Transactional(readOnly = true)
    public List<BalanceResponse> getBalances(Long groupId) {
        groupService.findGroupOrThrow(groupId);
        List<Member> members = memberService.getMembers(groupId).stream()
                .map(memberResponse -> memberService.findMemberInGroupOrThrow(groupId, memberResponse.getId()))
                .toList();
        List<Expense> expenses = expenseRepository.findByGroupIdWithSplits(groupId);

        Map<Long, BigDecimal> balances = new HashMap<>();
        for (Member member : members) {
            balances.put(member.getId(), BigDecimal.ZERO);
        }

        for (Expense expense : expenses) {
            Long payerId = expense.getPayer().getId();
            balances.merge(payerId, expense.getAmount(), BigDecimal::add);

            for (ExpenseSplit split : expense.getSplits()) {
                Long memberId = split.getMember().getId();
                balances.merge(memberId, split.getShareAmount().negate(), BigDecimal::add);
            }
        }

        return members.stream()
                .map(member -> new BalanceResponse(
                        member.getId(),
                        member.getName(),
                        balances.getOrDefault(member.getId(), BigDecimal.ZERO)))
                .toList();
    }
}
