import java.math.BigDecimal;

/**
 * Represents a checking account.
 *
 * Checking accounts charge a transaction fee
 * on withdrawal and transfer operations.
 */
public class CheckingAccount extends Account {

    private static final int FEE_PERCENT = 2;

    /**
     * Creates a checking account.
     *
     * @param customer account owner
     * @param firstMoney initial balance
     * @param accountNumber unique account number
     */
    public CheckingAccount(Customer customer, BigDecimal firstMoney, String accountNumber) {
        super(customer, firstMoney, accountNumber);
        this.setType(AccountType.CHECKING);
    }

    /**
     * Returns the transaction fee percentage.
     *
     * @return fee percentage
     */
    public int getFee() {
        return FEE_PERCENT;
    }
}
