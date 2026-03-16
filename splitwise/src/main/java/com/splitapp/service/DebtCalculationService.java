package com.splitapp.service;

import com.splitapp.model.DebtEntry;
import com.splitapp.model.Expense;
import com.splitapp.model.ExpenseParticipant;
import com.splitapp.model.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Calculates net balances and produces a simplified list of payments
 * that minimises the number of transactions (debt simplification algorithm).
 */
public class DebtCalculationService {

    /**
     * Returns net balance per userId:
     *   positive  = this person is owed money
     *   negative  = this person owes money
     */
    public Map<Integer, BigDecimal> calculateNetBalances(List<Expense> expenses, List<User> members) {
        Map<Integer, BigDecimal> balances = new HashMap<>();
        for (User u : members) balances.put(u.getId(), BigDecimal.ZERO);

        for (Expense expense : expenses) {
            int payer = expense.getPaidByUserId();
            BigDecimal paid = expense.getAmount();

            // Credit the payer the full amount
            balances.merge(payer, paid, BigDecimal::add);

            // Deduct each participant's share
            for (ExpenseParticipant p : expense.getParticipants()) {
                balances.merge(p.getUserId(), p.getShareAmount().negate(), BigDecimal::add);
            }
        }
        return balances;
    }

    /**
     * Simplifies debts: given net balances, produce the minimum number of transfers.
     * Uses a greedy creditor/debtor matching algorithm.
     */
    public List<DebtEntry> simplify(Map<Integer, BigDecimal> balances, Map<Integer, String> nameMap) {
        // Separate into creditors (positive balance) and debtors (negative balance)
        List<int[]>         debtorIds   = new ArrayList<>();
        List<BigDecimal>    debtAmounts = new ArrayList<>();
        List<int[]>         creditorIds = new ArrayList<>();
        List<BigDecimal>    credAmounts = new ArrayList<>();

        for (Map.Entry<Integer, BigDecimal> entry : balances.entrySet()) {
            BigDecimal bal = entry.getValue().setScale(2, RoundingMode.HALF_UP);
            if (bal.compareTo(BigDecimal.ZERO) < 0) {
                debtorIds.add(new int[]{entry.getKey()});
                debtAmounts.add(bal.negate());
            } else if (bal.compareTo(BigDecimal.ZERO) > 0) {
                creditorIds.add(new int[]{entry.getKey()});
                credAmounts.add(bal);
            }
        }

        // Convert to mutable lists of BigDecimal
        List<BigDecimal> debts   = new ArrayList<>(debtAmounts);
        List<BigDecimal> credits = new ArrayList<>(credAmounts);

        List<DebtEntry> result = new ArrayList<>();
        int d = 0, c = 0;

        while (d < debtorIds.size() && c < creditorIds.size()) {
            BigDecimal debt   = debts.get(d);
            BigDecimal credit = credits.get(c);
            BigDecimal transfer = debt.min(credit);

            if (transfer.compareTo(new BigDecimal("0.01")) < 0) { d++; continue; }

            int fromId = debtorIds.get(d)[0];
            int toId   = creditorIds.get(c)[0];
            result.add(new DebtEntry(
                fromId, nameMap.getOrDefault(fromId, "User " + fromId),
                toId,   nameMap.getOrDefault(toId,   "User " + toId),
                transfer
            ));

            debts.set(d, debt.subtract(transfer));
            credits.set(c, credit.subtract(transfer));

            if (debts.get(d).compareTo(BigDecimal.ZERO) == 0)   d++;
            if (credits.get(c).compareTo(BigDecimal.ZERO) == 0) c++;
        }

        return result;
    }
}
