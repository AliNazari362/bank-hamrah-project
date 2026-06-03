import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.UUID;

enum TransactionStatus {SUCCESSFUL, FAILED, IN_PROGRESS, PENDING}

enum TransactionType {
    DEPOSIT {
        @Override
        public Transaction execute(Account origin, Account destination, BigDecimal amount) throws Exception {
            validator.validateAmount(amount);
            validator.validateAccountNotNull(destination, "Destination");
            validator.validateAccountNotBlocked(destination);

            destination.addAccountBalance(amount);
            return null;
        }

        @Override
        public ArrayList<Account> getRequiredAccounts(Account origin, Account destination) {
            ArrayList<Account> accounts = new ArrayList<>();
            accounts.add(Bank.getInstance().getBankAccount());

            if (destination != null)
                accounts.add(destination);
            return accounts;
        }
    },
    WITHDRAW {
        @Override
        public Transaction execute(Account origin, Account destination, BigDecimal amount) throws Exception {
            validator.validateAmount(amount);
            validator.validateAccountNotNull(origin, "Origin");
            validator.validateAccountNotBlocked(origin);

            BigDecimal feeAmount = BigDecimal.ZERO;
            Transaction feeTransaction = null;

            if (origin instanceof CheckingAccount)
                feeAmount = amount.multiply(BigDecimal.valueOf(((CheckingAccount) origin).getFee() / 100.0));

            validator.validateSufficientBalance(origin, amount.add(feeAmount));

            if (origin instanceof SavingAccount)
                validator.validateSavingAccountIsReached(origin);

            origin.subtractAccountBalance(amount);

            if (feeAmount.compareTo(BigDecimal.ZERO) > 0) {
                Account bank = Bank.getInstance().getBankAccount();
                origin.subtractAccountBalance(feeAmount);
                bank.addAccountBalance(feeAmount);

                feeTransaction = new Transaction(TransactionType.FEE, feeAmount, origin, bank);
                feeTransaction.setStatus(TransactionStatus.SUCCESSFUL);
                feeTransaction.setDescription("Successfully (for withdraw).");
            }
            return feeTransaction;
        }

        @Override
        public ArrayList<Account> getRequiredAccounts(Account origin, Account destination) {
            ArrayList<Account> accounts = new ArrayList<>();
            if (origin != null)
                accounts.add(origin);

            if (origin instanceof CheckingAccount) {
                accounts.add(Bank.getInstance().getBankAccount());
            }
            return accounts;
        }
    },
    TRANSFER {
        @Override
        public Transaction execute(Account origin, Account destination, BigDecimal amount) throws Exception {
            validator.validateAmount(amount);
            validator.validateAccountNotNull(origin, "Origin");
            validator.validateAccountNotNull(destination, "Destination");
            validator.validateDifferentAccounts(origin, destination);
            validator.validateAccountNotBlocked(origin);
            validator.validateAccountNotBlocked(destination);

            BigDecimal feeAmount = BigDecimal.ZERO;
            Transaction feeTransaction = null;

            if (origin instanceof CheckingAccount) {
                feeAmount = amount.multiply(BigDecimal.valueOf(((CheckingAccount) origin).getFee() / 100.0));
            }

            validator.validateSufficientBalance(origin, amount.add(feeAmount));

            if (origin instanceof SavingAccount) {
                validator.validateSavingAccountIsReached(origin);
            }

            origin.subtractAccountBalance(amount);
            destination.addAccountBalance(amount);


            if (feeAmount.compareTo(BigDecimal.ZERO) > 0) {
                Account bank = Bank.getInstance().getBankAccount();
                origin.subtractAccountBalance(feeAmount);
                bank.addAccountBalance(feeAmount);

                feeTransaction = new Transaction(TransactionType.FEE, feeAmount, origin, bank);
                feeTransaction.setStatus(TransactionStatus.SUCCESSFUL);
                feeTransaction.setDescription("System Fee Applied");
            }

            return feeTransaction;
        }

        @Override
        public ArrayList<Account> getRequiredAccounts(Account origin, Account destination) {
            ArrayList<Account> accounts = new ArrayList<>();
            if (origin != null)
                accounts.add(origin);
            if (destination != null)
                accounts.add(destination);

            return accounts;
        }
    },
    FEE {
        @Override
        public Transaction execute(Account origin, Account destination, BigDecimal amount) throws Exception {
            validator.validateAmount(amount);
            validator.validateAccountNotNull(origin, "Origin (customer)");
            validator.validateAccountNotNull(destination, "Destination (bank)");
            validator.validateAccountNotBlocked(origin);
            validator.validateAccountNotBlocked(destination);

            BigDecimal decimalFee;
            if (origin instanceof CheckingAccount)
                decimalFee = amount.multiply(BigDecimal.valueOf(((CheckingAccount) origin).getFee() / 100.0));
            else
                return null;
            validator.validateSufficientBalance(origin, decimalFee);

            origin.subtractAccountBalance(decimalFee);
            destination.addAccountBalance(decimalFee);
            return null;
        }

        @Override
        public ArrayList<Account> getRequiredAccounts(Account origin, Account destination) {
            ArrayList<Account> accounts = new ArrayList<>();
            if (origin != null)
                accounts.add(origin);

            if (origin instanceof CheckingAccount) {
                accounts.add(Bank.getInstance().getBankAccount());
            }
            return accounts;
        }
    },
    INTEREST_PERIOD {
        @Override
        public Transaction execute(Account origin, Account destination, BigDecimal amount) throws Exception {
            validator.validateAccountNotNull(origin, "Origin (bank)");
            validator.validateAccountNotNull(destination, "Destination (saving)");
            validator.validateAccountIsSavingAccount(destination);
            validator.validateAccountNotBlocked(origin);

            BigDecimal interest;
            if (destination instanceof SavingAccount savingAccount) {
                interest = destination.getAccountBalance()
                        .multiply(savingAccount.getInterestRate())
                        .multiply(BigDecimal.valueOf(1 / 12.0))
                        .multiply(BigDecimal.valueOf(1 / 100.0));
            } else return null;
            validator.validateSufficientBalance(origin, interest);

            origin.subtractAccountBalance(interest);
            destination.addAccountBalance(interest);
            return null;
        }

        @Override
        public ArrayList<Account> getRequiredAccounts(Account origin, Account destination) {
            ArrayList<Account> accounts = new ArrayList<>();
            accounts.add(Bank.getInstance().getBankAccount());

            if (destination != null)
                accounts.add(destination);
            return accounts;
        }
    };

    abstract Transaction execute(Account origin, Account destination, BigDecimal amount) throws Exception;

    abstract ArrayList<Account> getRequiredAccounts(Account origin, Account destination);

    final TransactionValidator validator = new TransactionValidator();
}

/**
 * Represents a banking transaction.
 *
 * A transaction may be:
 * <ul>
 *     <li>Deposit</li>
 *     <li>Withdraw</li>
 *     <li>Transfer</li>
 *     <li>Fee collection</li>
 *     <li>Interest payment</li>
 * </ul>
 */
public class Transaction implements Serializable {

    private final UUID transactionId;
    private final TransactionType type;
    private final BigDecimal amount;
    private final Timestamp transactionDate;
    private final Account destination, origin;

    private String description;
    private TransactionStatus status;

    public Transaction(
            TransactionType type, BigDecimal amount,
            Account origin, Account destination) {
        this.type = type;
        this.amount = amount;
        this.destination = destination;
        this.origin = origin;
        this.transactionId = UUID.randomUUID();
        this.status = TransactionStatus.PENDING;
        this.transactionDate = new Timestamp(System.currentTimeMillis());
    }

    public TransactionType getType() {
        return type;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Account getOrigin() {
        return origin;
    }

    public Account getDestination() {
        return destination;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setStatus(TransactionStatus status) {
        this.status = status;
    }

    public Timestamp getTransactionDate() {
        return transactionDate;
    }

    public void setDescription(String desc) {
        description = desc;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return String.format("%s (%s):\n- %s\n- %s\n- %s \n%s%s",
                type, transactionId,
                "Date: " + transactionDate.toLocalDateTime(),
                "Amount: " + amount,
                "Status: " + status,
                origin != null ? "- From: " + origin.getAccountNumber() + "\n" : "",
                destination != null ? "- To: " + destination.getAccountNumber() + "\n" : "");
    }

    public static class InvalidAmountException extends Exception {
        public InvalidAmountException(String message) {
            super(message);
        }
    }

    public static class SameAccountTransferException extends Exception {
        public SameAccountTransferException(String message) {
            super(message);
        }
    }
}