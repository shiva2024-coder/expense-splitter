package com.expensesplitter.service;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.SettlementResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Service for simplifying group debts into a minimum set of payments.
 * <p>
 * Uses a greedy max-matching algorithm on net balances to produce the fewest
 * transactions needed to settle all outstanding debts within a group.
 */
@Service
public class DebtSimplificationService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private final BalanceService balanceService;

    /**
     * Creates the service with required dependencies.
     *
     * @param balanceService used to compute member net balances
     */
    public DebtSimplificationService(BalanceService balanceService) {
        this.balanceService = balanceService;
    }

    /**
     * Generates a simplified payment plan that settles all member balances.
     * <p>
     * Matches the largest creditor with the largest debtor repeatedly until all
     * debts are cleared, minimizing the number of transactions.
     *
     * @param groupId identifier of the group whose settlements should be calculated
     * @return list of payment instructions from debtor to creditor
     * @throws ResourceNotFoundException if the group does not exist
     */
    public List<SettlementResponse> simplifyDebts(Long groupId) {
        List<BalanceResponse> balances = balanceService.getBalances(groupId);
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
                    settlementAmount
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

    /**
     * Returns {@code true} if the amount is within the rounding tolerance,
     * treating near-zero values as zero.
     *
     * @param amount balance amount to check
     * @return whether the amount is effectively zero
     */
    private boolean isEffectivelyZero(BigDecimal amount) {
        return amount.abs().compareTo(TOLERANCE) < 0;
    }

    /**
     * Internal node used by the greedy settlement algorithm to track
     * a member's outstanding credit or debt amount.
     */
    private record BalanceNode(Long memberId, String memberName, BigDecimal amount) {

        /**
         * Creates a node from a balance response, storing the absolute amount.
         *
         * @param balance member balance used to populate the node
         */
        BalanceNode(BalanceResponse balance) {
            this(balance.getMemberId(), balance.getMemberName(), balance.getNetBalance().abs());
        }

        /**
         * Returns a copy of this node with an updated amount.
         *
         * @param newAmount remaining credit or debt after a partial settlement
         * @return new node with the given amount
         */
        BalanceNode withAmount(BigDecimal newAmount) {
            return new BalanceNode(memberId, memberName, newAmount);
        }
    }
}
