import org.mindrot.jbcrypt.BCrypt;

import java.io.Serializable;
import java.sql.Timestamp;

/**
 * Represents a bank customer.
 *
 * Each customer owns an AccountManager
 * and may have multiple bank accounts.
 */
public class Customer implements Serializable {

    private final AccountManager accountManager;
    private final String nationalCode;
    private final Timestamp createdDate;
    private final String firstName;
    private final String lastName;
    private String hashedPassword;

    /**
     * Creates a new customer.
     *
     * @param nationalCode national identification code
     * @param firstName first name
     * @param lastName last name
     */
    public Customer(
            String nationalCode,
            String firstName, String lastName) {
        this.nationalCode = nationalCode;
        this.firstName = firstName;
        this.lastName = lastName;
        this.accountManager = new AccountManager(this);
        this.createdDate = new Timestamp(System.currentTimeMillis());
    }

    public String getNationalCode() {
        return nationalCode;
    }

    public String getName() {
        return firstName + " " + lastName;
    }

    public AccountManager getAccountManager() {
        return accountManager;
    }

    /**
     * Sets a new password and stores its hash.
     *
     * @param plainPassword raw password
     */
    public void setPassword(String plainPassword) {
        this.hashedPassword = BCrypt.hashpw(plainPassword, BCrypt.gensalt());
    }

    public String getInfo() {
        return getName() + "(" + nationalCode + ").\n" +
                "Created at: " + createdDate.toLocalDateTime();
    }

    /**
     * Verifies the provided password.
     *
     * @param inputPassword password to verify
     * @throws PasswordIsNotCorrectException
     * if verification fails
     */
    public void verifyPassword(String inputPassword) throws PasswordIsNotCorrectException {
        if (hashedPassword == null) {
            throw new PasswordIsNotCorrectException(
                    "Password has not been set.");
        }

        if (!BCrypt.checkpw(inputPassword, hashedPassword))
            throw new PasswordIsNotCorrectException(
                    "For the user (" + this.nationalCode + ") password is not correct");
    }

    public static class PasswordIsNotCorrectException extends Exception {
        public PasswordIsNotCorrectException(String message) {
            super(message);
        }
    }
}