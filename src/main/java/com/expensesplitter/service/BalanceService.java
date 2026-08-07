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

@Service
public class BalanceService {

    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;
    private final MemberService memberService;

    public BalanceService(ExpenseRepository expenseRepository,
                          GroupService groupService,
                          MemberService memberService) {
        this.expenseRepository = expenseRepository;
        this.groupService = groupService;
        this.memberService = memberService;
    }

    /**
     * Positive balance means the member is owed money; negative means they owe others.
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
