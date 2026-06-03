import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Utility class used for system-wide logging.
 * <p>
 * Supports:
 * <ul>
 *     <li>Application logs</li>
 *     <li>Thread test logs</li>
 * </ul>
 */
public class SystemLogger {
    private static final Path LOG_FILE = Path.of("logs", "system.log");
    private static final Path THREAD_TEST_LOG_FILE = Path.of("logs", "thread_test.log");

    static {
        java.io.File logDir = new java.io.File("./logs");
        if (!logDir.exists()) {
            logDir.mkdirs();
        }
    }

    private SystemLogger() {
        throw new AssertionError("Utility class");
    }

    /**
     * Writes a message to the main system log.
     *
     * @param message log message
     */
    public static synchronized void log(String message) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(LOG_FILE.toFile(), true))) {
            writer.println(LocalDateTime.now() + " - " + message);
        } catch (IOException e) {
            System.err.println("Failed to write log: " + e.getMessage());
        }
    }

    public static synchronized void logThreadTestMessage(String message) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(THREAD_TEST_LOG_FILE.toFile(), true))) {
            writer.println(message);
        } catch (IOException e) {
            System.err.println("Failed to write log: " + e.getMessage());
        }
    }
}
