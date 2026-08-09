package com.expensesplitter.service;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.SettlementResponse;
import com.expensesplitter.model.Group;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Service for simplifying group debts into a minimum set of payments.
 * <p>
 * Uses a greedy max-matching algorithm on net balances converted into a
 * settlement currency to produce the fewest transactions needed to settle up.
 */
@Service
public class DebtSimplificationService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private final BalanceService balanceService;
    private final GroupService groupService;

    public DebtSimplificationService(BalanceService balanceService, GroupService groupService) {
        this.balanceService = balanceService;
        this.groupService = groupService;
    }

    public List<SettlementResponse> simplifyDebts(Long groupId) {
        Group group = groupService.findGroupOrThrow(groupId);
        return simplifyDebts(groupId, group.getDefaultCurrency());
    }

    public List<SettlementResponse> simplifyDebts(Long groupId, String settlementCurrency) {
        Group group = groupService.findGroupOrThrow(groupId);
        String targetCurrency = settlementCurrency == null || settlementCurrency.isBlank()
                ? group.getDefaultCurrency()
                : settlementCurrency;

        List<BalanceResponse> balances = balanceService.getBalances(groupId, targetCurrency);
        PriorityQueue<BalanceNode> creditors = new PriorityQueue<>(
                Comparator.comparing(BalanceNode::amount).reversed());
        PriorityQueue<BalanceNode> debtors = new PriorityQueue<>(
                Comparator.comparing(BalanceNode::amount).reversed());

        for (BalanceResponse balance : balances) {
            if (isEffectivelyZero(balance.getNetBalance())) {
                continue;
            }
            if (balance.getNetBalance().compareTo(ZERO) > 0) {
                creditors.add(new BalanceNode(balance));
            } else {
                debtors.add(new BalanceNode(balance));
            }
        }

        List<SettlementResponse> settlements = new ArrayList<>();

        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            BalanceNode creditor = creditors.poll();
            BalanceNode debtor = debtors.poll();

            BigDecimal settlementAmount = creditor.amount.min(debtor.amount);
            settlements.add(new SettlementResponse(
                    debtor.memberId,
                    debtor.memberName,
                    creditor.memberId,
                    creditor.memberName,
                    settlementAmount,
                    targetCurrency
            ));

            BigDecimal remainingCredit = creditor.amount.subtract(settlementAmount);
            BigDecimal remainingDebt = debtor.amount.subtract(settlementAmount);

            if (remainingCredit.compareTo(TOLERANCE) > 0) {
                creditors.add(creditor.withAmount(remainingCredit));
            }
            if (remainingDebt.compareTo(TOLERANCE) > 0) {
                debtors.add(debtor.withAmount(remainingDebt));
            }
        }

        return settlements;
    }

    private boolean isEffectivelyZero(BigDecimal amount) {
        return amount.abs().compareTo(TOLERANCE) < 0;
    }

    private record BalanceNode(Long memberId, String memberName, BigDecimal amount) {

        BalanceNode(BalanceResponse balance) {
            this(balance.getMemberId(), balance.getMemberName(), balance.getNetBalance().abs());
        }

        BalanceNode withAmount(BigDecimal newAmount) {
            return new BalanceNode(memberId, memberName, newAmount);
        }
    }
}
