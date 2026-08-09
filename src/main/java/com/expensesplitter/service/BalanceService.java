package com.expensesplitter.service;

import com.expensesplitter.currency.CurrencySupport;
import com.expensesplitter.currency.ExchangeRateService;
import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.model.Expense;
import com.expensesplitter.model.ExpenseSplit;
import com.expensesplitter.model.Group;
import com.expensesplitter.model.Member;
import com.expensesplitter.repository.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for calculating member net balances within a group.
 * <p>
 * Tracks balances in each expense's original currency and can convert them into
 * a settlement currency using live Frankfurter exchange rates.
 */
@Service
public class BalanceService {

    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;
    private final MemberService memberService;
    private final ExchangeRateService exchangeRateService;

    public BalanceService(ExpenseRepository expenseRepository,
                          GroupService groupService,
                          MemberService memberService,
                          ExchangeRateService exchangeRateService) {
        this.expenseRepository = expenseRepository;
        this.groupService = groupService;
        this.memberService = memberService;
        this.exchangeRateService = exchangeRateService;
    }

    @Transactional(readOnly = true)
    public List<BalanceResponse> getBalances(Long groupId) {
        Group group = groupService.findGroupOrThrow(groupId);
        return getBalances(groupId, group.getDefaultCurrency());
    }

    @Transactional(readOnly = true)
    public List<BalanceResponse> getBalances(Long groupId, String settlementCurrency) {
        Group group = groupService.findGroupOrThrow(groupId);
        String targetCurrency = settlementCurrency == null || settlementCurrency.isBlank()
                ? group.getDefaultCurrency()
                : CurrencySupport.normalizeCurrencyCode(settlementCurrency);

        List<Member> members = memberService.getMembers(groupId).stream()
                .map(memberResponse -> memberService.findMemberInGroupOrThrow(groupId, memberResponse.getId()))
                .toList();
        List<Expense> expenses = expenseRepository.findByGroupIdWithSplits(groupId);

        Map<Long, Map<String, BigDecimal>> balancesByMemberAndCurrency = new HashMap<>();
        for (Member member : members) {
            balancesByMemberAndCurrency.put(member.getId(), new HashMap<>());
        }

        for (Expense expense : expenses) {
            String expenseCurrency = expense.getCurrency();
            Long payerId = expense.getPayer().getId();
            mergeBalance(balancesByMemberAndCurrency, payerId, expenseCurrency, expense.getAmount());

            for (ExpenseSplit split : expense.getSplits()) {
                Long memberId = split.getMember().getId();
                mergeBalance(balancesByMemberAndCurrency, memberId, expenseCurrency,
                        split.getShareAmount().negate());
            }
        }

        return members.stream()
                .map(member -> toBalanceResponse(member, balancesByMemberAndCurrency.get(member.getId()), targetCurrency))
                .toList();
    }

    private BalanceResponse toBalanceResponse(Member member,
                                              Map<String, BigDecimal> balancesByCurrency,
                                              String settlementCurrency) {
        Map<String, BigDecimal> nativeBalances = new LinkedHashMap<>();
        BigDecimal convertedTotal = BigDecimal.ZERO;

        for (Map.Entry<String, BigDecimal> entry : balancesByCurrency.entrySet()) {
            BigDecimal nativeBalance = CurrencySupport.scaleMoney(entry.getValue());
            if (nativeBalance.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            nativeBalances.put(entry.getKey(), nativeBalance);
            convertedTotal = convertedTotal.add(
                    exchangeRateService.convert(nativeBalance, entry.getKey(), settlementCurrency));
        }

        return new BalanceResponse(
                member.getId(),
                member.getName(),
                settlementCurrency,
                CurrencySupport.scaleMoney(convertedTotal),
                nativeBalances
        );
    }

    private void mergeBalance(Map<Long, Map<String, BigDecimal>> balancesByMemberAndCurrency,
                              Long memberId,
                              String currency,
                              BigDecimal delta) {
        balancesByMemberAndCurrency
                .computeIfAbsent(memberId, ignored -> new HashMap<>())
                .merge(currency, delta, BigDecimal::add);
    }
}
