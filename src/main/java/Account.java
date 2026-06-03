import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Abstract base class for all bank account types.
 *
 * <p>This class provides common functionality for
 * checking accounts and saving accounts including:
 *
 * <ul>
 *     <li>Balance management</li>
 *     <li>Transaction history</li>
 *     <li>Thread-safe monetary operations</li>
 *     <li>Account metadata</li>
 * </ul>
 *
 * All monetary operations are protected using
 * a ReentrantLock to ensure thread safety.
 */
abstract public class Account implements Serializable {

    private final String accountNumber;
    private BigDecimal accountBalance;
    private final Customer owner;
    private final Timestamp accountCreationDate;
    private boolean accountIsBlocked;
    private final ArrayList<Transaction> transactionHistory;
    private AccountType type;
    private transient Lock accountLock = new ReentrantLock();

    /**
     * Creates a new bank account.
     *
     * @param owner owner of the account
     * @param firstMoney initial account balance
     * @param accountNumber unique account number
     */
    public Account(Customer owner, BigDecimal firstMoney, String accountNumber) {
        this.accountNumber = accountNumber;
        this.owner = owner;
        this.accountBalance = BigDecimal.ZERO.add(firstMoney);
        this.accountCreationDate = new Timestamp(System.currentTimeMillis());
        this.accountIsBlocked = false;
        this.transactionHistory = new ArrayList<>();
    }

    @Serial
    private void readObject(ObjectInputStream inputStream) throws IOException, ClassNotFoundException {
        inputStream.defaultReadObject();
        accountLock = new ReentrantLock();
    }

    public AccountType getType() {
        return type;
    }

    public void setType(AccountType type) {
        this.type = type;
    }

    public boolean isBlocked() {
        return accountIsBlocked;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    /**
     * Withdraws money from the account balance.
     * This method only performs balance subtraction.
     * Validation must be handled before calling it.
     *
     * @param amount amount to withdraw
     */
    public void subtractAccountBalance(BigDecimal amount) {
        accountLock.lock();
        try {
            this.accountBalance = accountBalance.subtract(amount);
        } finally {
            accountLock.unlock();
        }
    }

    public void setAccountBalance(BigDecimal amount) {
        accountLock.lock();
        try {
            this.accountBalance = amount;
        } finally {
            accountLock.unlock();
        }
    }

    /**
     * Deposits money into the account.
     * This operation is thread-safe.
     *
     * @param amount amount to deposit
     */
    public void addAccountBalance(BigDecimal amount) {
        accountLock.lock();
        try {
            this.accountBalance = accountBalance.add(amount);
        } finally {
            accountLock.unlock();
        }
    }

    public BigDecimal getAccountBalance() {
        return accountBalance;
    }

    public boolean checkMinBalanceIsOk(BigDecimal amount) {
        BigDecimal minBalance;
        minBalance = type.getMinBalance();
        return getAccountBalance().subtract(amount).compareTo(minBalance) >= 0;
    }

    /**
     * Adds a transaction to the account history.
     *
     * @param transaction transaction to register
     */
    public void addTransaction(Transaction transaction) {
        accountLock.lock();
        try {
            transactionHistory.add(transaction);
        } finally {
            accountLock.unlock();
        }
    }

    public List<Transaction> getTransactionHistory() {
        return Collections.unmodifiableList(transactionHistory);
    }

    /**
     * Returns a formatted textual summary
     * of the account state.
     *
     * @return account information
     */
    public String getInfo() {
        return accountNumber + " (" + type.toString().toLowerCase() + "):\n" +
                "Balance: " + accountBalance + "\n" +
                "Created at: " + accountCreationDate.toLocalDateTime() + "\n" +
                "Status: " + (accountIsBlocked ? "Off (Block)" : "On (Active)");
    }

    /**
     * Acquires the account lock.
     * Used during atomic transfer operations.
     */
    public void lock() {
        accountLock.lock();
    }

    /**
     * Acquires the account unlock.
     * Used during atomic transfer operations.
     */
    public void unlock() {
        accountLock.unlock();
    }

    public boolean checkAccountCanSubtract(BigDecimal amount) {
        return getAccountBalance().compareTo(amount) > 0;
    }

    public static class InsufficientFundsException extends Exception {
        public InsufficientFundsException(String message) {
            super(message);
        }
    }

    public static class AccountIsBlockedException extends Exception {
        public AccountIsBlockedException(String message) {
            super(message);
        }
    }

    public static class MinimumBalanceViolationException extends Exception {
        public MinimumBalanceViolationException(String message) {
            super(message);
        }
    }
}