import java.math.BigDecimal;

/**
 * Performs business-rule validation for
 * banking transactions.
 */
public class TransactionValidator {

    public void validateAmount(BigDecimal amount)
            throws Transaction.InvalidAmountException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new Transaction.InvalidAmountException("Amount must be positive: " + amount);
        }
    }

    public void validateAccountNotNull(Account account, String accountType)
            throws AccountManager.AccountNotFoundException {
        if (account == null) {
            throw new AccountManager.AccountNotFoundException(accountType + " account is null");
        }
    }

    public void validateAccountNotBlocked(Account account)
            throws Account.AccountIsBlockedException {
        if (account.isBlocked()) {
            throw new Account.AccountIsBlockedException(account.getAccountNumber() + " account is blocked");
        }
    }

    public void validateSavingAccountIsReached(Account account)
            throws SavingAccount.MaxTransactionReached {
        if (account instanceof SavingAccount savingAccount) {
            if (savingAccount.hasReachedTransactionLimit()) {
                throw new SavingAccount.MaxTransactionReached(
                        "Transactions of " + account.getAccountNumber() + " reached the final limit.");
            }
        }
    }

    public void validateSufficientBalance(Account account, BigDecimal amount)
            throws Account.InsufficientFundsException, Account.MinimumBalanceViolationException {
        if (!account.checkAccountCanSubtract(amount)) {
            throw new Account.InsufficientFundsException(account.getAccountNumber() + " balance is not enough.");
        }
        if (!account.checkMinBalanceIsOk(amount)) {
            throw new Account.MinimumBalanceViolationException(
                    account.getAccountNumber() + " is fewer than minimum balance.");
        }
    }

    public void validateDifferentAccounts(Account origin, Account destination)
            throws Transaction.SameAccountTransferException {
        if (origin.getAccountNumber().equalsIgnoreCase(destination.getAccountNumber())) {
            throw new Transaction.SameAccountTransferException("Cannot transfer to same account");
        }
    }

    public void validateAccountIsSavingAccount(Account account)
            throws AccountManager.AccountNotFoundException {
        if (!(account instanceof SavingAccount)) {
            throw new AccountManager.AccountNotFoundException("Destination must be a SavingAccount");
        }
    }
}