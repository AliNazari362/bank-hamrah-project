import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Supported account types in the banking system.
 *
 * Each account type defines:
 * <ul>
 *     <li>Minimum required balance</li>
 *     <li>Concrete account implementation</li>
 * </ul>
 */
enum AccountType {
    CHECKING {
        @Override
        public BigDecimal getMinBalance() {
            return BigDecimal.valueOf(5);
        }

        @Override
        public Account create(Customer owner, BigDecimal firstMoney, String accountNumber) {
            return new CheckingAccount(owner, firstMoney, accountNumber);
        }
    },
    SAVING {
        @Override
        public BigDecimal getMinBalance() {
            return BigDecimal.valueOf(20);
        }

        @Override
        public Account create(Customer owner, BigDecimal firstMoney, String accountNumber) {
            return new SavingAccount(owner, firstMoney, accountNumber);
        }
    };

    public abstract BigDecimal getMinBalance();

    public abstract Account create(Customer owner, BigDecimal firstMoney, String accountNumber);
}

/**
 * Manages all accounts owned by a specific customer.
 *
 * Responsible for:
 * <ul>
 *     <li>Creating new accounts</li>
 *     <li>Searching accounts</li>
 *     <li>Maintaining account ownership</li>
 * </ul>
 */
public class AccountManager implements Serializable {

    private final Customer owner;
    private final HashMap<String, Account> accountMap;

    /**
     * Creates an account manager for a customer.
     *
     * @param customer account owner
     */
    public AccountManager(Customer customer) {
        owner = customer;
        accountMap = new HashMap<>();
    }

    /**
     * Generates a random 16-digit account number.
     *
     * Uniqueness is verified separately before
     * account creation.
     *
     * @return generated account number
     */
    private String generateAccountNumber() {
        Random randomDigits = new Random();
        StringBuilder numberAccount = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            numberAccount.append(randomDigits.nextInt(10));
        }
        return numberAccount.toString();
    }

    private boolean accountExists(String accountNumber){
        try {
            Bank.getInstance().getCustomerManagement().getAccountByNumber(accountNumber);
            return true;
        } catch (AccountManager.AccountNotFoundException e) {
            return false;
        }
    }

    /**
     * Creates and registers a new account.
     *
     * The initial balance must satisfy the minimum
     * balance requirement of the selected account type.
     *
     * @param firstMoney initial balance
     * @param type account type
     * @return true if account creation succeeds
     */
    synchronized public boolean addAccount(BigDecimal firstMoney, AccountType type) {
        if (firstMoney.compareTo(type.getMinBalance()) < 0)
            return false;

        String accountNumber;
        do {
            accountNumber = generateAccountNumber();
        } while (accountExists(accountNumber));

        Account account = type.create(owner, firstMoney, accountNumber);
        accountMap.put(accountNumber, account);
        return true;
    }

    /**
     * Registers an existing account object.
     *
     * Mainly used during data loading and
     * deserialization processes.
     *
     * @param newAccount account to register
     * @return true if account is valid
     */
    synchronized public boolean addAccount(Account newAccount) {
        if (newAccount.getAccountBalance().compareTo(newAccount.getType().getMinBalance()) < 0)
            return false;

        accountMap.put(newAccount.getAccountNumber(), newAccount);
        return true;
    }

    /**
     * Finds an account by its account number.
     *
     * @param accountNumber account number
     * @return matching account
     * @throws AccountNotFoundException
     *         if account does not exist
     */
    public Account getAccountByNumber(String accountNumber) throws AccountNotFoundException {
        Account account = accountMap.get(accountNumber);
        if (account != null)
            return account;
        else
            throw new AccountNotFoundException(accountNumber + " does not exist.");
    }

    /**
     * Returns all customer accounts.
     *
     * @return account map indexed by account number
     */
    public Map<String, Account> getAccountMap() {
        return Collections.unmodifiableMap(accountMap);
    }

    public static class AccountNotFoundException extends Exception {
        public AccountNotFoundException(String message) {
            super(message);
        }
    }
}
