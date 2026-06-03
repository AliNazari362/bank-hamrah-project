import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Central banking system singleton.
 *
 * Responsible for:
 * <ul>
 *     <li>Customer management</li>
 *     <li>Transaction processing</li>
 *     <li>Persistence</li>
 *     <li>Background scheduled tasks</li>
 * </ul>
 *
 * This class is implemented as a thread-safe
 * Singleton.
 */
public class Bank implements Serializable {

    private static transient Bank instance;
    private static final transient String FILE_DATA = "bank_data.ser";
    private static final String BANK_NAME = "Melli";
    private static final int TRANSACTION_THREAD_POOL_SIZE = 20;

    private transient TransactionProcessor transactionProcessor;
    private transient ExecutorService transactionThreadPool;
    private transient ScheduledExecutorService backgroundExecutor;
    private final CustomerManagement customerManagement;
    private final Account bankAccount;
    private final Customer admin;

    /**
     * Creates and initializes the banking system.
     *
     * This constructor is private because the class
     * follows the Singleton design pattern.
     */
    private Bank() {
        customerManagement = new CustomerManagement();
        admin = new Customer("0000000000", "Bank", BANK_NAME);
        customerManagement.add(admin);
        bankAccount = new CheckingAccount(admin, BigDecimal.valueOf(1000), "0000000000");
        admin.getAccountManager().addAccount(bankAccount);

        transactionProcessor = new TransactionProcessor();
        transactionProcessor.attachObserver(new ConsoleObserver());
        transactionProcessor.attachObserver(new TransactionFileObserver());

        transactionThreadPool = Executors.newFixedThreadPool(TRANSACTION_THREAD_POOL_SIZE);
        backgroundExecutor = Executors.newSingleThreadScheduledExecutor();
        startBackgroundServices();
    }

    /**
     * Reinitializes transient resources after
     * deserialization.
     *
     * @param in object input stream
     */
    @Serial
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        transactionThreadPool = Executors.newFixedThreadPool(TRANSACTION_THREAD_POOL_SIZE);
        backgroundExecutor = Executors.newSingleThreadScheduledExecutor();
        transactionProcessor = new TransactionProcessor();
        transactionProcessor.attachObserver(new ConsoleObserver());
        transactionProcessor.attachObserver(new TransactionFileObserver());
        startBackgroundServices();
    }

    /**
     * Starts all scheduled background services.
     *
     * Includes:
     * <ul>
     *     <li>Automatic saving</li>
     *     <li>Interest calculation</li>
     *     <li>System reporting</li>
     * </ul>
     */
    private void startBackgroundServices() {
        SystemLogger.log("Starting background services...");
        backgroundExecutor.scheduleAtFixedRate(this::autoSave, 1, 1, TimeUnit.HOURS);
        scheduleDailyInterestCalculation();
        scheduleDailyStatusReport();
        SystemLogger.log("Background services started successfully");
    }

    /**
     * Automatically saves the current system state.
     */
    private void autoSave() {
        try {
            saveBankData();
            SystemLogger.log("[AUTO-SAVE] System state saved.");
        } catch (Exception e) {
            SystemLogger.log("[AUTO-SAVE] ERROR: " + e.getMessage());
        }
    }

    /**
     * Schedules daily interest deposits for all
     * saving accounts.
     */
    private void scheduleDailyInterestCalculation() {
        long initialDelay = getDelayUntilMidnight();

        backgroundExecutor.scheduleAtFixedRate(() -> {
            for (Account account : getCustomerManagement().getAccountsByType(AccountType.SAVING).values()) {
                SavingAccount savingAccount = (SavingAccount) account;
                savingAccount.depositInterest();
            }
        }, initialDelay, 24, TimeUnit.HOURS);
    }

    /**
     * Schedules generation of daily system reports.
     */
    private void scheduleDailyStatusReport() {
        long initialDelay = getDelayUntilMidnight();
        backgroundExecutor.scheduleAtFixedRate(this::generateSystemReport, initialDelay, 24, TimeUnit.HOURS);
    }

    /**
     * Generates a summary report about the current
     * state of the banking system.
     */
    private void generateSystemReport() {
        int customerCount = customerManagement.getCustomers().size();
        int accountCount = customerManagement.getAllAccounts().size();
        int transactionCount = TransactionProcessor.getTransactionCount();
        String report = String.format(
                "[REPORT] System Status - Customers: %d, Accounts: %d, Transactions: %d",
                customerCount, accountCount, transactionCount);
        SystemLogger.log(report);
    }

    /**
     * Calculates the delay until the next midnight.
     *
     * @return milliseconds until next midnight
     */
    private long getDelayUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return Duration.between(now, midnight).toMillis();
    }

    public ExecutorService getTransactionThreadPool() {
        return transactionThreadPool;
    }

    public static String getBankName() {
        return BANK_NAME;
    }

    public Account getBankAccount() {
        return bankAccount;
    }

    /**
     * Returns the singleton bank instance.
     *
     * If persisted data exists, it is loaded from
     * disk before creating a new instance.
     *
     * @return singleton bank instance
     */
    synchronized public static Bank getInstance() {
        if (instance == null) {
            Bank loaded = loadFromFile();
            instance = loaded != null ? loaded : new Bank();
        }
        return instance;
    }

    public CustomerManagement getCustomerManagement() {
        return customerManagement;
    }

    public TransactionProcessor getTransactionProcessor() {
        return transactionProcessor;
    }

    synchronized public void saveBankData() {
        try {
            FileStorage.saveObject(FILE_DATA, this);
            SystemLogger.log("Bank data and customer data is saved.");
        } catch (IOException err) {
            SystemLogger.log("Failed to save data. data is lost : " + err.getMessage());
        }
    }

    private static Bank loadFromFile() {
        try {
            if (FileStorage.fileExists(FILE_DATA)) {
                Bank loadedBank = (Bank) FileStorage.loadObject(FILE_DATA);
                SystemLogger.log("Bank data loaded successfully.");
                return loadedBank;
            }
        } catch (IOException | ClassNotFoundException e) {
            SystemLogger.log("ERROR|Bank data may be lost: " + e.getMessage());
        }
        return null;
    }

    private void shutdownTransactionPool() {
        if (transactionThreadPool != null) {
            transactionThreadPool.shutdown();
            try {
                if (!transactionThreadPool.awaitTermination(10, TimeUnit.SECONDS)) {
                    transactionThreadPool.shutdownNow();
                }
            } catch (InterruptedException e) {
                transactionThreadPool.shutdownNow();
            }
            SystemLogger.log("Transaction thread pool shutdown");
        }
    }

    public void shutdown() {
        shutdownTransactionPool();
        backgroundExecutor.shutdown();
    }
}