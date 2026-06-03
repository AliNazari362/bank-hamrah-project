/**
 * Observer that prints transaction
 * information to the console.
 */
public class ConsoleObserver implements TransactionObserver {

    /**
     * Displays the completed transaction.
     *
     * @param event completed transaction
     */
    @Override
    public void onTransactionCompleted(Transaction event) {
        System.out.println(event);
    }
}
