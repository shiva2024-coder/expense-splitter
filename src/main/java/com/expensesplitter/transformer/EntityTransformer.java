package com.expensesplitter.transformer;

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

/**
 * Maps domain entities to API response DTOs.
 * <p>
 * Keeps controllers and services free of field-by-field mapping logic by
 * centralizing entity-to-response transformations for groups, members, and
 * expenses.
 */
@Component
public class EntityTransformer {

    /**
     * Converts a group entity to its API response representation.
     *
     * @param group persisted group entity
     * @return group response with counts and metadata
     */
    public GroupResponse toGroupResponse(Group group) {
        GroupResponse response = new GroupResponse();
        response.setId(group.getId());
        response.setName(group.getName());
        response.setDescription(group.getDescription());
        response.setDefaultCurrency(group.getDefaultCurrency());
        response.setCreatedAt(group.getCreatedAt());
        response.setMemberCount(group.getMembers().size());
        response.setExpenseCount(group.getExpenses().size());
        return response;
    }

    /**
     * Converts a member entity to its API response representation.
     *
     * @param member persisted member entity
     * @return member response with id and name
     */
    public MemberResponse toMemberResponse(Member member) {
        return new MemberResponse(member.getId(), member.getName());
    }

    /**
     * Converts a list of member entities to API responses.
     *
     * @param members persisted member entities
     * @return member responses in the same order
     */
    public List<MemberResponse> toMemberResponses(List<Member> members) {
        return members.stream().map(this::toMemberResponse).toList();
    }

    /**
     * Converts an expense entity to its API response representation.
     *
     * @param expense persisted expense entity with splits loaded
     * @return expense response including payer and per-member shares
     */
    public ExpenseResponse toExpenseResponse(Expense expense) {
        ExpenseResponse response = new ExpenseResponse();
        response.setId(expense.getId());
        response.setDescription(expense.getDescription());
        response.setAmount(expense.getAmount());
        response.setCurrency(expense.getCurrency());
        response.setSplitType(expense.getSplitType());
        response.setPayer(toMemberResponse(expense.getPayer()));
        response.setCreatedAt(expense.getCreatedAt());
        response.setSplits(expense.getSplits().stream()
                .map(this::toExpenseSplitResponse)
                .toList());
        return response;
    }

    /**
     * Converts a list of expense entities to API responses.
     *
     * @param expenses persisted expense entities
     * @return expense responses in the same order
     */
    public List<ExpenseResponse> toExpenseResponses(List<Expense> expenses) {
        return expenses.stream().map(this::toExpenseResponse).toList();
    }

    /**
     * Converts an expense split entity to its API response representation.
     *
     * @param split persisted split with member loaded
     * @return split response with member id, name, and share amount
     */
    private ExpenseSplitResponse toExpenseSplitResponse(ExpenseSplit split) {
        return new ExpenseSplitResponse(
                split.getMember().getId(),
                split.getMember().getName(),
                split.getShareAmount()
        );
    }
}
