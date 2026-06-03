import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Represents a saving account.
 *
 * Saving accounts:
 * <ul>
 *     <li>Earn periodic interest</li>
 *     <li>Have monthly transaction limits</li>
 * </ul>
 */
public class SavingAccount extends Account {

    private static final int MAX_TRANSACTION = 6;
    private static final double INTEREST_RATE_YEARLY = 23.5;
    private final BigDecimal interestRate;
    private LocalDateTime startCalculationDate;
    private int maxAllowedTransactions;

    /**
     * Creates a saving account.
     *
     * @param customer account owner
     * @param firstMoney initial balance
     * @param accountNumber unique account number
     */
    public SavingAccount(Customer customer, BigDecimal firstMoney, String accountNumber) {
        super(customer, firstMoney, accountNumber);
        this.startCalculationDate = LocalDateTime.now();
        this.maxAllowedTransactions = MAX_TRANSACTION;
        this.setType(AccountType.SAVING);
        this.interestRate = BigDecimal.valueOf(INTEREST_RATE_YEARLY);
    }

    /**
     * Returns the annual interest rate.
     *
     * @return annual interest rate
     */
    public BigDecimal getInterestRate() {
        return interestRate;
    }

    /**
     * Checks whether the account has exceeded
     * the allowed number of monthly transactions.
     *
     * @return true if transaction limit is reached
     */
    public boolean hasReachedTransactionLimit() {
        int realTransactionSize = 0;
        for (Transaction transaction : getTransactionHistory()) {
            if (transaction.getTransactionDate().toLocalDateTime().isAfter(startCalculationDate)) {
                if (transaction.getType() == TransactionType.TRANSFER || transaction.getType() == TransactionType.WITHDRAW)
                    realTransactionSize += 1;
            }
        }
        return maxAllowedTransactions <= realTransactionSize;
    }

    /**
     * Deposits monthly interest if a full month
     * has elapsed since the last calculation.
     */
    public void depositInterest() {
        if (getDelayUntilNextMonth() <= 0) {
            Transaction transaction = new Transaction(
                    TransactionType.INTEREST_PERIOD, null, Bank.getInstance().getBankAccount(), this);
            TransactionProcessor processor = Bank.getInstance().getTransactionProcessor();
            processor.processAsync(transaction).thenAccept((res) -> {
                Bank.getInstance().saveBankData();
                if(transaction.getStatus() == TransactionStatus.SUCCESSFUL) {
                    maxAllowedTransactions = MAX_TRANSACTION;
                    startCalculationDate = LocalDateTime.now();
                }
                System.out.println(res);
            });
        }
    }

    /**
     * Calculates remaining time until the next
     * monthly interest calculation period.
     *
     * @return milliseconds until next month
     */
    private long getDelayUntilNextMonth() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextMonth = startCalculationDate.plusMonths(1);
        return Duration.between(now, nextMonth).toMillis();
    }

    public static class MaxTransactionReached extends Exception {
        public MaxTransactionReached(String message) {
            super(message);
        }
    }
}