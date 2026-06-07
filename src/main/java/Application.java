import javax.sound.midi.SysexMessage;
import java.util.Scanner;

/**
 * Application bootstrapper.
 * <p>
 * Initializes resources and
 * starts the interactive session.
 */
public class Application {

    /**
     * Starts the banking application.
     */
    public void run() {
        Bank bank = Bank.getInstance();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down all services...");
            SystemLogger.log("Customer thread pool shutdown");
            bank.shutdown();
            bank.saveBankData();
        }));

        Scanner scanner = new Scanner(System.in);
        CustomerSession session = new CustomerSession();
        while (true) {
            if (!session.handleSession(scanner)) break;
        }
    }
}
