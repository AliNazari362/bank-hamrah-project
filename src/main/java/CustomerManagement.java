import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages all customers registered
 * in the banking system.
 */
public class CustomerManagement implements Serializable {

    private final HashMap<String, Customer> customersMap;

    /**
     * Creates an empty customer registry.
     */
    public CustomerManagement() {
        customersMap = new HashMap<>();
    }

    public Map<String, Customer> getCustomers() {
        return Collections.unmodifiableMap(customersMap);
    }

    /**
     * Registers a new customer.
     *
     * @param nationalCode national code
     * @param firstName first name
     * @param lastName last name
     * @return true if customer added
     */
    public boolean add(String nationalCode, String firstName, String lastName) {
        try {
            find(nationalCode);
            return false;
        } catch (CustomerNotFoundException e) {
            Customer newCustomer = new Customer(nationalCode, firstName, lastName);
            customersMap.put(nationalCode, newCustomer);
            return true;
        }
    }

    /**
     * Registers a new customer.
     *
     * @param newCustomer new customer
     */
    public boolean add(Customer newCustomer) {
        try {
            find(newCustomer.getNationalCode());
            return false;
        } catch (CustomerNotFoundException e) {
            customersMap.put(newCustomer.getNationalCode(), newCustomer);
            return true;
        }
    }

    /**
     * Finds a customer by national code.
     *
     * @param userNationalCode customer identifier
     * @return matching customer
     * @throws CustomerNotFoundException
     * if customer does not exist
     */
    public Customer find(String userNationalCode) throws CustomerNotFoundException {
        Customer customer = customersMap.get(userNationalCode);
        if (customer != null)
            return customer;
        else
            throw new CustomerNotFoundException("Customer not found: " + userNationalCode);
    }

    /**
     * Authenticates a customer.
     *
     * @param nationalCode customer identifier
     * @param plainPassword raw password
     * @return authenticated customer
     * or null if authentication fails
     */
    public Customer login(String nationalCode, String plainPassword) {
        try {
            Customer customer = find(nationalCode);
            customer.verifyPassword(plainPassword);
            return customer;
        } catch (CustomerNotFoundException | Customer.PasswordIsNotCorrectException err) {
            System.out.println(err.getMessage());
            return null;
        }
    }

    /**
     * Searches for an account by account number.
     *
     * @param numberAccount account number
     * @return matching account
     * @throws AccountManager.AccountNotFoundException
     * if account does not exist
     */
    public Account getAccountByNumber(String numberAccount) throws AccountManager.AccountNotFoundException {
        for (Customer customer : customersMap.values()) {
            Account account = customer.getAccountManager().getAccountMap().get(numberAccount);
            if (account != null) return account;
        }
        throw new AccountManager.AccountNotFoundException(numberAccount + " does not exist.");
    }

    public HashMap<String, Account> getAllAccounts() {
        HashMap<String, Account> allAccounts = new HashMap<>();
        for (Customer customer : customersMap.values()) {
            for (Account account : customer.getAccountManager().getAccountMap().values()) {
                allAccounts.put(account.getAccountNumber(), account);
            }
        }
        return allAccounts;
    }

    /**
     * Searches for an account by type.
     *
     * @param type account Type
     * @return matching account
     */
    public HashMap<String, Account> getAccountsByType(AccountType type) {
        HashMap<String, Account> specificAccountType = new HashMap<>();
        for (Account account : getAllAccounts().values()) {
            if(account.getType() == type)
                specificAccountType.put(account.getAccountNumber(), account);
        }
        return specificAccountType;
    }

    public static class CustomerNotFoundException extends Exception {
        public CustomerNotFoundException(String message) {
            super(message);
        }
    }
}
