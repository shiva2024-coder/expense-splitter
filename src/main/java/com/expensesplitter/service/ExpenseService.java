package com.expensesplitter.service;

import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.dto.SplitShareRequest;
import com.expensesplitter.exception.BusinessValidationException;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.mapper.EntityMapper;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.ExpenseSplit;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.repository.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ExpenseService {

    private static final int MONEY_SCALE = 2;

    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;
    private final MemberService memberService;
    private final EntityMapper entityMapper;

    public ExpenseService(ExpenseRepository expenseRepository,
                          GroupService groupService,
                          MemberService memberService,
                          EntityMapper entityMapper) {
        this.expenseRepository = expenseRepository;
        this.groupService = groupService;
        this.memberService = memberService;
        this.entityMapper = entityMapper;
    }

    @Transactional
    public ExpenseResponse createExpense(Long groupId, CreateExpenseRequest request) {
        Group group = groupService.findGroupOrThrow(groupId);
        Member payer = memberService.findMemberInGroupOrThrow(groupId, request.getPayerId());
        List<Member> groupMembers = memberService.getMembers(groupId).stream()
                .map(memberResponse -> memberService.findMemberInGroupOrThrow(groupId, memberResponse.getId()))
                .toList();

        if (groupMembers.isEmpty()) {
            throw new BusinessValidationException("Cannot add expense to a group without members");
        }

        Map<Long, BigDecimal> shareByMemberId = calculateShares(groupId, request, groupMembers);

        Expense expense = new Expense();
        expense.setDescription(request.getDescription());
        expense.setAmount(request.getAmount());
        expense.setSplitType(request.getSplitType());
        expense.setGroup(group);
        expense.setPayer(payer);

        for (Map.Entry<Long, BigDecimal> entry : shareByMemberId.entrySet()) {
            ExpenseSplit split = new ExpenseSplit();
            split.setExpense(expense);
            split.setMember(memberService.findMemberInGroupOrThrow(groupId, entry.getKey()));
            split.setShareAmount(entry.getValue());
            expense.getSplits().add(split);
        }

        return entityMapper.toExpenseResponse(expenseRepository.save(expense));
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenses(Long groupId) {
        groupService.findGroupOrThrow(groupId);
        return entityMapper.toExpenseResponses(expenseRepository.findByGroupIdWithSplits(groupId));
    }

    @Transactional(readOnly = true)
    public ExpenseResponse getExpense(Long groupId, Long expenseId) {
        Expense expense = expenseRepository.findByIdAndGroupIdWithDetails(expenseId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Expense not found with id: " + expenseId + " in group: " + groupId));
        return entityMapper.toExpenseResponse(expense);
    }

    private Map<Long, BigDecimal> calculateShares(Long groupId,
                                                  CreateExpenseRequest request,
                                                  List<Member> groupMembers) {
        return switch (request.getSplitType()) {
            case EQUAL_ALL -> splitEqually(request.getAmount(), groupMembers);
            case EQUAL_SELECTED -> splitEquallyAmongSelected(groupId, request);
            case CUSTOM -> splitCustom(groupId, request);
        };
    }

    private Map<Long, BigDecimal> splitEqually(BigDecimal amount, List<Member> members) {
        int participantCount = members.size();
        BigDecimal baseShare = amount.divide(BigDecimal.valueOf(participantCount), MONEY_SCALE, RoundingMode.DOWN);
        BigDecimal allocated = baseShare.multiply(BigDecimal.valueOf(participantCount));
        BigDecimal remainder = amount.subtract(allocated);

        Map<Long, BigDecimal> shares = new HashMap<>();
        for (int i = 0; i < members.size(); i++) {
            BigDecimal share = baseShare;
            if (i == 0) {
                share = share.add(remainder);
            }
            shares.put(members.get(i).getId(), share);
        }
        return shares;
    }

    private Map<Long, BigDecimal> splitEquallyAmongSelected(Long groupId, CreateExpenseRequest request) {
        List<SplitShareRequest> selected = request.getSplits();
        if (selected == null || selected.isEmpty()) {
            throw new BusinessValidationException("EQUAL_SELECTED split requires at least one participant");
        }

        Set<Long> uniqueMemberIds = new HashSet<>();
        for (SplitShareRequest split : selected) {
            if (!uniqueMemberIds.add(split.getMemberId())) {
                throw new BusinessValidationException("Duplicate member in split list: " + split.getMemberId());
            }
            memberService.findMemberInGroupOrThrow(groupId, split.getMemberId());
        }

        List<Member> participants = uniqueMemberIds.stream()
                .map(memberId -> memberService.findMemberInGroupOrThrow(groupId, memberId))
                .toList();

        return splitEqually(request.getAmount(), participants);
    }

    private Map<Long, BigDecimal> splitCustom(Long groupId, CreateExpenseRequest request) {
        List<SplitShareRequest> splits = request.getSplits();
        if (splits == null || splits.isEmpty()) {
            throw new BusinessValidationException("CUSTOM split requires at least one share entry");
        }

        BigDecimal totalShares = BigDecimal.ZERO;
        Map<Long, BigDecimal> shareByMemberId = new HashMap<>();

        for (SplitShareRequest split : splits) {
            if (shareByMemberId.containsKey(split.getMemberId())) {
                throw new BusinessValidationException("Duplicate member in custom split: " + split.getMemberId());
            }
            if (split.getShareAmount() == null) {
                throw new BusinessValidationException("Share amount is required for CUSTOM split");
            }
            memberService.findMemberInGroupOrThrow(groupId, split.getMemberId());
            shareByMemberId.put(split.getMemberId(), split.getShareAmount());
            totalShares = totalShares.add(split.getShareAmount());
        }

        if (totalShares.compareTo(request.getAmount()) != 0) {
            throw new BusinessValidationException(
                    "Custom split amounts must sum to expense amount. Expected "
                            + request.getAmount() + " but got " + totalShares);
        }

        return shareByMemberId;
    }
}
