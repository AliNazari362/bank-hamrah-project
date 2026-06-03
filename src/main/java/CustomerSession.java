import java.math.BigDecimal;
import java.util.Scanner;

/**
 * Interactive customer session.
 * <p>
 * Handles:
 * <ul>
 *     <li>Authentication</li>
 *     <li>Account management</li>
 *     <li>Transactions</li>
 *     <li>ATM simulations</li>
 * </ul>
 */
public class CustomerSession {

    private final Bank bank;
    private final TransactionProcessor processor;
    private final CustomerManagement customerManagement;

    private Account account;
    private Customer customer;
    private boolean isAccountLoggedIn;
    private boolean sessionActive;

    public CustomerSession() {
        bank = Bank.getInstance();
        customerManagement = bank.getCustomerManagement();
        processor = bank.getTransactionProcessor();
        sessionActive = false;
        isAccountLoggedIn = false;
    }

    /**
     * Processes one interaction cycle
     * of the command-line interface.
     *
     * @param scanner console scanner
     */
    public boolean handleSession(Scanner scanner) {
        if (sessionActive && customer != null) {
            if (isAccountLoggedIn && account != null)
                showAccountMenu(scanner);
            else
                return showCustomerMenu(scanner);
        } else
            return showGuestMenu(scanner);
        return true;
    }

    private void showAccountMenu(Scanner scanner) {
        System.out.println(account.getInfo());
        System.out.println("\nAvailable commands: [new] [history] [logout]");
        System.out.print("Enter command: ");

        String com = scanner.nextLine();
        switch (com) {
            case "new" -> {
                System.out.println("\n--- New Transaction ---");
                System.out.println("Valid types: DEPOSIT, WITHDRAW, TRANSFER");
                System.out.print("Enter transaction type: ");
                String type = scanner.nextLine();
                System.out.print("Enter amount: ");
                BigDecimal amount;
                try {
                    amount = BigDecimal.valueOf(Long.parseLong(scanner.nextLine()));
                } catch (NumberFormatException e) {
                    System.out.println("Invalid amount.");
                    break;
                }
                System.out.println(executeTransaction(type, amount, scanner));
            }
            case "history" -> {
                System.out.println("\n--- Transaction History ---");
                for (Transaction transaction : account.getTransactionHistory()) {
                    System.out.println(transaction);
                }
            }
            case "logout" -> {
                isAccountLoggedIn = false;
                account = null;
                System.out.println("Logged out from account.");
            }
            default -> System.out.println("Invalid command. Use: new, history, logout");
        }
    }

    private boolean showGuestMenu(Scanner scanner) {
        System.out.println("\n=== Welcome to " + Bank.getBankName() + " Bank ===");
        System.out.println("Available commands: [login] [create] [simulate] [exit]");
        System.out.print("Enter command: ");

        String com = scanner.nextLine();
        switch (com) {
            case "login" -> {
                System.out.println("\n--- Customer Login ---");
                System.out.print("Enter national code: ");
                String nationalCode = scanner.nextLine();
                System.out.print("Enter password: ");
                String password = scanner.nextLine();
                System.out.println(login(nationalCode, password));
            }
            case "create" -> {
                System.out.println("\n--- Create New Customer ---");
                System.out.print("Enter national code: ");
                String nationalCode = scanner.nextLine();
                System.out.print("Enter first name: ");
                String firstName = scanner.nextLine();
                System.out.print("Enter last name: ");
                String lastName = scanner.nextLine();
                System.out.println(addCustomer(nationalCode, firstName, lastName, scanner));
            }
            case "simulate" -> {
                System.out.println("\n--- Starting ATM Simulation ---");
                int atmCount;
                int ops;
                try {
                    System.out.print("Enter number of ATMs to simulate: ");
                    atmCount = Integer.parseInt(scanner.nextLine());
                    System.out.print("Enter operations per ATM: ");
                    ops = Integer.parseInt(scanner.nextLine());
                } catch (NumberFormatException e) {
                    System.out.println("Invalid amount or operations.");
                    break;
                }
                for (int i = 1; i <= atmCount; i++) {
                    new Thread(new ATMSimulator(String.valueOf(i), ops)).start();
                }
                System.out.println("Simulation running in background. Check logs!");
            }
            case "exit" -> {
                bank.saveBankData();
                System.out.println("Thank you for using " + Bank.getBankName() + " Bank. Goodbye!");
                return false;
            }
            default -> System.out.println("Invalid command. Use: login, create, exit");
        }
        return true;

    }

    private boolean showCustomerMenu(Scanner scanner) {
        System.out.println("\nAvailable commands: [open] [login] [show] [logout] [exit]");
        System.out.print("Enter command: ");

        String com = scanner.nextLine();
        switch (com) {
            case "open" -> {
                System.out.println("\n--- Open New Account ---");
                System.out.println("Account types: CHECKING, SAVING");
                System.out.print("Enter account type: ");
                String type = scanner.nextLine();
                System.out.println(openAccount(type, scanner));
            }
            case "login" -> {
                System.out.print("Enter account number: ");
                System.out.println(goToAccount(scanner));
            }
            case "show" -> {
                System.out.println("\n--- Your Accounts ---");
                for (Account acc : customer.getAccountManager().getAccountMap().values()) {
                    System.out.println(acc.getInfo());
                    System.out.println("------------------------");
                }
            }
            case "logout" -> {
                sessionActive = false;
                bank.saveBankData();
                System.out.println("Logged out from customer session.");
            }
            case "exit" -> {
                bank.saveBankData();
                System.out.println("Thank you for using " + Bank.getBankName() + " Bank. Goodbye!");
                return false;
            }
            default -> System.out.println("Invalid command. Use: open, login, show, logout, exit");
        }
        return true;
    }

    /**
     * Register new customer.
     *
     * @param nationalCode national code
     * @param firstName first code
     * @param lastName last code
     * @param scanner scanner
     * @return operation result
     */
    private String addCustomer(String nationalCode, String firstName, String lastName, Scanner scanner) {

        if (nationalCode == null || nationalCode.trim().isEmpty()) {
            return "ERROR: National code cannot be empty";
        }
        if (firstName == null || firstName.trim().isEmpty()) {
            return "ERROR: First name cannot be empty";
        }
        if (lastName == null || lastName.trim().isEmpty()) {
            return "ERROR: Last name cannot be empty";
        }

        if (customerManagement.add(nationalCode, firstName, lastName)) {
            String log = "SUCCESS: Customer " + firstName + " " + lastName + " (" + nationalCode + ") added.";
            SystemLogger.log(log);
            try {
                customer = customerManagement.find(nationalCode);
            } catch (CustomerManagement.CustomerNotFoundException e) {
                System.out.println(e.getMessage());
            }
            System.out.print("\nSet your password: ");
            String plainPass = scanner.nextLine();
            if (plainPass.isBlank()) return "ERROR: Password cannot be blank";
            customer.setPassword(plainPass);
            sessionActive = true;
            bank.saveBankData();
            return log;
        } else
            return "FAILED: Customer with national code " + nationalCode + " already exists.";
    }

    /**
     * Authenticates a customer.
     *
     * @param nationalCode national code
     * @param plainPass password
     * @return operation result
     */
    private String login(String nationalCode, String plainPass) {

        if (nationalCode == null || nationalCode.trim().isEmpty()) {
            return "ERROR: National code cannot be empty";
        }
        if (plainPass == null || plainPass.trim().isEmpty()) {
            return "ERROR: Password cannot be empty";
        }

        customer = customerManagement.login(nationalCode, plainPass);
        if (customer != null) {
            String log = "SUCCESS: Welcome " + customer.getName() + "!";
            SystemLogger.log(log);
            sessionActive = true;
            return log;
        } else {
            return "FAILED: Invalid national code or password.";
        }
    }

    /**
     * Opens a new bank account
     * for the current customer.
     *
     * @param type    account type
     * @param scanner console scanner
     * @return operation result
     */
    private String openAccount(String type, Scanner scanner) {

        AccountType accountType;
        if (type.equalsIgnoreCase("checking"))
            accountType = AccountType.CHECKING;
        else if (type.equalsIgnoreCase("saving"))
            accountType = AccountType.SAVING;
        else
            return "ERROR: Invalid account type. Use CHECKING or SAVING";

        System.out.print("Enter initial amount (Minimum balance required: " + accountType.getMinBalance() + "$): ");

        BigDecimal initialAmount;
        try {
            initialAmount = BigDecimal.valueOf(Long.parseLong(scanner.nextLine()));
        } catch (NumberFormatException e) {
            return "ERROR: Initial amount must be number";
        }

        if (initialAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return "ERROR: Initial amount must be positive";
        }

        if (customer.getAccountManager().addAccount(initialAmount, accountType)) {
            String log = "SUCCESS: " + type.toUpperCase() + " account opened for " + customer.getName();
            SystemLogger.log(log);
            bank.saveBankData();
            return log;
        } else
            return "FAILED: Minimum balance required for " +
                    type.toUpperCase() + " account is " + accountType.getMinBalance() + "$";
    }

    private String goToAccount(Scanner scanner) {
        String numberAccount = scanner.nextLine();
        try {
            account = customer.getAccountManager().getAccountByNumber(numberAccount);
            isAccountLoggedIn = true;
            String log = "Logged into account: " + account.getAccountNumber();
            SystemLogger.log(log);
            return log;
        } catch (AccountManager.AccountNotFoundException err) {
            return "ERROR: Account number '" + numberAccount + "' does not exist in your accounts.";
        }
    }

    /**
     * Creates and submits
     * a transaction request.
     *
     * @param type transaction type
     * @param amount transaction amount
     * @param scanner console scanner
     * @return operation result
     */
    private String executeTransaction(String type, BigDecimal amount, Scanner scanner) {
        try {
            TransactionType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            return "ERROR: Invalid transaction type. Use DEPOSIT, WITHDRAW, or TRANSFER";
        }

        return switch (type.toUpperCase()) {
            case "DEPOSIT" -> deposit(amount);
            case "WITHDRAW" -> withdraw(amount);
            case "TRANSFER" -> transfer(amount, scanner);
            default -> "ERROR: Unknown transaction type";
        };
    }

    private String deposit(BigDecimal amount) {
        Transaction transaction = new Transaction(TransactionType.DEPOSIT, amount, null, account);
        processor.processAsync(transaction).thenAccept((res) -> {
            bank.saveBankData();
            System.out.println(res);
        });
        return "Deposit submitted, waiting for result...";
    }

    private String transfer(BigDecimal amount, Scanner scanner) {
        System.out.print("Enter destination account number: ");
        String destAccountNumber = scanner.nextLine();

        Account destination;
        try {
            destination = bank.getCustomerManagement()
                    .getAccountByNumber(destAccountNumber);
        } catch (AccountManager.AccountNotFoundException err) {
            return "ERROR: " + err.getMessage();
        }

        Transaction transaction = new Transaction(TransactionType.TRANSFER, amount, account, destination);
        processor.processAsync(transaction).thenAccept((res) -> {
            bank.saveBankData();
            System.out.println(res);
        });

        return "Transfer submitted, waiting for result...";
    }

    private String withdraw(BigDecimal amount) {
        Transaction transaction = new Transaction(TransactionType.WITHDRAW, amount, account, null);
        processor.processAsync(transaction).thenAccept((res) -> {
            bank.saveBankData();
            System.out.println(res);
        });
        return "Withdraw submitted, waiting for result...";
    }
}
