import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Random;

public class ATMSimulator implements Runnable {

    private final Bank bank;
    private final String atmId;
    private final int operationToPerform;

    public ATMSimulator(String atmId, int operationToPerform) {
        this.bank = Bank.getInstance();
        this.atmId = atmId;
        this.operationToPerform = operationToPerform;
    }

    @Override
    public void run() {
        SystemLogger.logThreadTestMessage("ATM " + atmId + " booting up...");
        Random random = new Random();

        ArrayList<Account> allAccounts = new ArrayList<>(bank.getCustomerManagement().getAllAccounts().values());
        if (allAccounts.size() < 2) {
            System.out.println("Not enough accounts to run ATM simulation.");
            return;
        }

        for (int i = 0; i < operationToPerform; i++) {
            Account acc1 = allAccounts.get(random.nextInt(allAccounts.size()));
            Account acc2;
            do {
                acc2 = allAccounts.get(random.nextInt(allAccounts.size()));
            } while (acc1.getAccountNumber().equals(acc2.getAccountNumber()));

            BigDecimal amount = BigDecimal.valueOf(random.nextInt(50) + 1);
            TransactionType type = random.nextBoolean() ? TransactionType.TRANSFER : TransactionType.WITHDRAW;
            
            Account destination = (type == TransactionType.TRANSFER) ? acc2 : null;
            Transaction tx = new Transaction(type, amount, acc1, destination);
            bank.getTransactionProcessor().processAsync(tx);
            
            try {
                Thread.sleep(random.nextInt(10)); 
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        SystemLogger.logThreadTestMessage("ATM " + atmId + " finished operations.");
    }
}
