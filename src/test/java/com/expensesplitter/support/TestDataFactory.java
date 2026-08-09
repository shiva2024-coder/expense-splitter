package com.expensesplitter.support;

import com.expensesplitter.currency.CurrencySupport;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.ExpenseSplit;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.model.SplitType;

import java.math.BigDecimal;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static Group group(String name) {
        return group(name, null);
    }

    public static Group group(String name, String description) {
        Group group = new Group();
        group.setName(name);
        group.setDescription(description);
        return group;
    }

    public static Member member(Group group, String name) {
        Member member = new Member();
        member.setName(name);
        member.setGroup(group);
        return member;
    }

    public static Expense expense(Group group, Member payer, String description, String amount, SplitType splitType) {
        Expense expense = new Expense();
        expense.setGroup(group);
        expense.setPayer(payer);
        expense.setDescription(description);
        expense.setAmount(new BigDecimal(amount));
        expense.setCurrency(CurrencySupport.DEFAULT_CURRENCY);
        expense.setSplitType(splitType);
        return expense;
    }

    public static ExpenseSplit split(Expense expense, Member member, String shareAmount) {
        ExpenseSplit split = new ExpenseSplit();
        split.setExpense(expense);
        split.setMember(member);
        split.setShareAmount(new BigDecimal(shareAmount));
        expense.getSplits().add(split);
        return split;
    }
}
