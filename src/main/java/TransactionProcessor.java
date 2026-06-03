import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

interface TransactionObserver {
    void onTransactionCompleted(Transaction transaction);
}

/**
 * Processes transactions asynchronously.
 * <p>
 * This class provides:
 * <ul>
 *     <li>Deadlock-safe account locking</li>
 *     <li>Rollback on failure</li>
 *     <li>Observer notifications</li>
 *     <li>Transaction statistics</li>
 * </ul>
 */
public class TransactionProcessor {

    private static final AtomicInteger transactionCount = new AtomicInteger(0);
    private final CopyOnWriteArrayList<TransactionObserver> observers = new CopyOnWriteArrayList<>();

    public static int getTransactionCount() {
        return transactionCount.get();
    }

    /**
     * Processes a transaction asynchronously.
     *
     * @param transaction transaction to execute
     * @return future containing execution result
     */
    public CompletableFuture<String> processAsync(Transaction transaction) {
        return CompletableFuture.supplyAsync(
                () -> processTransaction(transaction),
                Bank.getInstance().getTransactionThreadPool());
    }

    public void attachObserver(TransactionObserver observer) {
        observers.add(observer);
    }

    public void detachObserver(TransactionObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers(Transaction event) {
        for (TransactionObserver observer : observers) {
            try {
                observer.onTransactionCompleted(event);
            } catch (Exception e) {
                System.out.println(
                        "Observer Class " + observer.getClass() + " failed: " + e.getMessage());
            }
        }
    }

    /**
     * Executes a transaction atomically.
     * <p>
     * All involved accounts are locked before
     * execution and restored in case of failure.
     *
     * @param transaction transaction to execute
     * @return execution result message
     */
    private String processTransaction(Transaction transaction) {

        Account origin = transaction.getOrigin();
        Account destination = transaction.getDestination();

        Transaction subTransaction = null;

        boolean isOriginExist = origin != null;
        boolean isDestinationExist = destination != null;

        ArrayList<Account> accountsToLock = new ArrayList<>(
                transaction.getType().getRequiredAccounts(origin, destination));

        accountsToLock.sort(Comparator.comparing(Account::getAccountNumber));
        for (Account account : accountsToLock)
            account.lock();

        BigDecimal originBalance = BigDecimal.ZERO;
        BigDecimal destinationBalance = BigDecimal.ZERO;

        if (isOriginExist) originBalance = origin.getAccountBalance();
        if (isDestinationExist) destinationBalance = destination.getAccountBalance();

        try {
            transaction.setStatus(TransactionStatus.IN_PROGRESS);
            subTransaction = transaction.getType().execute(origin, destination, transaction.getAmount());
            transaction.setStatus(TransactionStatus.SUCCESSFUL);
            transaction.setDescription("Successfully.");
        } catch (Exception err) {
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setDescription("\nError: " + err.getMessage());

            if (isOriginExist) origin.setAccountBalance(originBalance);
            if (isDestinationExist) destination.setAccountBalance(destinationBalance);
        } finally {
            for (Account account : accountsToLock)
                account.unlock();
            transactionCount.incrementAndGet();
        }

        if (isOriginExist) origin.addTransaction(transaction);
        if (isDestinationExist) destination.addTransaction(transaction);

        if (subTransaction != null) {
            subTransaction.getOrigin().addTransaction(subTransaction);
            subTransaction.getDestination().addTransaction(subTransaction);
            notifyObservers(subTransaction);
        }

        notifyObservers(transaction);
        return transaction.getDescription();
    }
}