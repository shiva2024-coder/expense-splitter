package com.expensesplitter.mapper;

import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.dto.ExpenseSplitResponse;
import com.expensesplitter.dto.GroupResponse;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.ExpenseSplit;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EntityMapper {

    public GroupResponse toGroupResponse(Group group) {
        GroupResponse response = new GroupResponse();
        response.setId(group.getId());
        response.setName(group.getName());
        response.setDescription(group.getDescription());
        response.setCreatedAt(group.getCreatedAt());
        response.setMemberCount(group.getMembers().size());
        response.setExpenseCount(group.getExpenses().size());
        return response;
    }

    public MemberResponse toMemberResponse(Member member) {
        return new MemberResponse(member.getId(), member.getName());
    }

    public List<MemberResponse> toMemberResponses(List<Member> members) {
        return members.stream().map(this::toMemberResponse).toList();
    }

    public ExpenseResponse toExpenseResponse(Expense expense) {
        ExpenseResponse response = new ExpenseResponse();
        response.setId(expense.getId());
        response.setDescription(expense.getDescription());
        response.setAmount(expense.getAmount());
        response.setSplitType(expense.getSplitType());
        response.setPayer(toMemberResponse(expense.getPayer()));
        response.setCreatedAt(expense.getCreatedAt());
        response.setSplits(expense.getSplits().stream()
                .map(this::toExpenseSplitResponse)
                .toList());
        return response;
    }

    public List<ExpenseResponse> toExpenseResponses(List<Expense> expenses) {
        return expenses.stream().map(this::toExpenseResponse).toList();
    }

    private ExpenseSplitResponse toExpenseSplitResponse(ExpenseSplit split) {
        return new ExpenseSplitResponse(
                split.getMember().getId(),
                split.getMember().getName(),
                split.getShareAmount()
        );
    }
}
