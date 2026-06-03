import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.file.Path;

/**
 * Observer responsible for persisting
 * completed transactions into a log file.
 */
public class TransactionFileObserver implements TransactionObserver {

    private static final Path TRANSACTION_LOG_FILE = Path.of("logs","transactions.log");

    static {
        File logDir = new File("./logs");
        if (!logDir.exists()) {
            logDir.mkdirs();
        }
    }

    /**
     * Handles transaction completion events.
     *
     * @param event completed transaction
     */
    @Override
    public synchronized void onTransactionCompleted(Transaction event) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(TRANSACTION_LOG_FILE.toFile(), true))) {
            String logLine = String.format("%s | %s | %s | %.2f | %s | %s | %s",
                    event.getTransactionDate().toLocalDateTime(),
                    event.getTransactionId().toString(),
                    event.getType().toString(),
                    event.getAmount() != null ? event.getAmount() : BigDecimal.ZERO,
                    event.getOrigin() != null ? event.getOrigin().getAccountNumber() : "N/A",
                    event.getDestination() != null ? event.getDestination().getAccountNumber() : "N/A",
                    event.getStatus().toString());

            writer.println(logLine);
        } catch (IOException e) {
            System.err.println("Failed to write transaction log: " + e.getMessage());
        }
    }
}
