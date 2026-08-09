package com.expensesplitter.service;

import com.expensesplitter.currency.CurrencySupport;
import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.dto.SplitShareRequest;
import com.expensesplitter.exception.BusinessValidationException;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.transformer.EntityTransformer;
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

/**
 * Service for recording and retrieving shared expenses.
 * <p>
 * Handles expense creation with split calculation for equal-all, equal-selected,
 * and custom split types. Validates that payers and participants belong to the
 * group and that custom split amounts sum to the expense total.
 */
@Service
public class ExpenseService {

    private static final int MONEY_SCALE = 2;

    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;
    private final MemberService memberService;
    private final EntityTransformer entityTransformer;

    /**
     * Creates the service with required dependencies.
     *
     * @param expenseRepository persistence layer for expenses
     * @param groupService      used to validate group existence
     * @param memberService     used to resolve and validate members
     * @param entityTransformer maps expense entities to API responses
     */
    public ExpenseService(ExpenseRepository expenseRepository,
                          GroupService groupService,
                          MemberService memberService,
                          EntityTransformer entityTransformer) {
        this.expenseRepository = expenseRepository;
        this.groupService = groupService;
        this.memberService = memberService;
        this.entityTransformer = entityTransformer;
    }

    /**
     * Records a new expense in the given group with calculated member shares.
     *
     * @param groupId identifier of the group the expense belongs to
     * @param request expense details including payer, amount, split type, and shares
     * @return the created expense with generated splits
     * @throws ResourceNotFoundException        if the group or any referenced member is not found
     * @throws BusinessValidationException      if the group has no members or split validation fails
     */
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
        expense.setCurrency(CurrencySupport.normalizeCurrencyCode(request.getCurrency()));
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

        return entityTransformer.toExpenseResponse(expenseRepository.save(expense));
    }

    /**
     * Lists all expenses recorded in the given group.
     *
     * @param groupId identifier of the group whose expenses should be returned
     * @return expenses belonging to the group, including splits
     * @throws ResourceNotFoundException if the group does not exist
     */
    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenses(Long groupId) {
        groupService.findGroupOrThrow(groupId);
        return entityTransformer.toExpenseResponses(expenseRepository.findByGroupIdWithSplits(groupId));
    }

    /**
     * Returns a single expense scoped to the given group.
     *
     * @param groupId   identifier of the group the expense belongs to
     * @param expenseId identifier of the expense to retrieve
     * @return expense details including payer and splits
     * @throws ResourceNotFoundException if the expense does not exist in the group
     */
    @Transactional(readOnly = true)
    public ExpenseResponse getExpense(Long groupId, Long expenseId) {
        Expense expense = expenseRepository.findByIdAndGroupIdWithDetails(expenseId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Expense not found with id: " + expenseId + " in group: " + groupId));
        return entityTransformer.toExpenseResponse(expense);
    }

    /**
     * Dispatches share calculation to the strategy matching the requested split type.
     *
     * @param groupId      identifier of the group for member validation
     * @param request      expense request containing amount and split details
     * @param groupMembers all members in the group, used for equal-all splits
     * @return map of member id to share amount
     */
    private Map<Long, BigDecimal> calculateShares(Long groupId,
                                                  CreateExpenseRequest request,
                                                  List<Member> groupMembers) {
        return switch (request.getSplitType()) {
            case EQUAL_ALL -> splitEqually(request.getAmount(), groupMembers);
            case EQUAL_SELECTED -> splitEquallyAmongSelected(groupId, request);
            case CUSTOM -> splitCustom(groupId, request);
        };
    }

    /**
     * Splits an amount equally among the given members.
     * <p>
     * Any rounding remainder is assigned to the first member so the total
     * shares exactly equal the expense amount.
     *
     * @param amount  total amount to split
     * @param members participants who share the expense
     * @return map of member id to share amount
     */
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

    /**
     * Splits an amount equally among a selected subset of group members.
     *
     * @param groupId identifier of the group for member validation
     * @param request expense request with the selected participant list
     * @return map of member id to share amount
     * @throws BusinessValidationException if no participants are provided or duplicates exist
     */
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

    /**
     * Assigns explicitly specified share amounts to members.
     *
     * @param groupId identifier of the group for member validation
     * @param request expense request with per-member share amounts
     * @return map of member id to share amount
     * @throws BusinessValidationException if shares are missing, duplicated, or do not sum to the total
     */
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
