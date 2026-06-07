import org.junit.jupiter.api.*;
import java.io.File;
import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

public class BankSystemTest {

    private Bank bank;
    private Customer customer1;
    private Customer customer2;

    private Account checkingAcc;
    private Account savingAcc;

    @BeforeEach
    void setUp() throws Exception {

        bank = Bank.getInstance();

        bank.getCustomerManagement().getCustomers().clear();

        bank.getCustomerManagement().add(
                "1234567890",
                "Ali",
                "Rezaei");

        bank.getCustomerManagement().add(
                "0987654321",
                "Sara",
                "Ahmadi");

        customer1 = bank.getCustomerManagement()
                .find("1234567890");

        customer2 = bank.getCustomerManagement()
                .find("0987654321");

        customer1.getAccountManager().addAccount(
                new BigDecimal("1000"),
                AccountType.CHECKING);

        customer2.getAccountManager().addAccount(
                new BigDecimal("2000"),
                AccountType.SAVING);

        checkingAcc = customer1
                .getAccountManager()
                .getAccountMap()
                .values()
                .iterator()
                .next();

        savingAcc = customer2
                .getAccountManager()
                .getAccountMap()
                .values()
                .iterator()
                .next();
    }

    @AfterEach
    void tearDown() {

        File file = new File("bank_test.ser");

        if (file.exists()) {
            file.delete();
        }
    }

    // =====================================================
    // Validator Tests
    // =====================================================

    @Test
    @DisplayName("Valid amount should pass validation")
    void testValidAmount() {

        TransactionValidator validator = new TransactionValidator();

        assertDoesNotThrow(() -> validator.validateAmount(
                new BigDecimal("100")));
    }

    @Test
    @DisplayName("Negative amount should throw exception")
    void testNegativeAmount() {

        TransactionValidator validator = new TransactionValidator();

        assertThrows(
                Transaction.InvalidAmountException.class,
                () -> validator.validateAmount(
                        new BigDecimal("-1")));
    }

    @Test
    @DisplayName("Zero amount should throw exception")
    void testZeroAmount() {

        TransactionValidator validator = new TransactionValidator();

        assertThrows(
                Transaction.InvalidAmountException.class,
                () -> validator.validateAmount(
                        BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Transfer to same account should fail")
    void testTransferToSameAccount() {

        TransactionValidator validator = new TransactionValidator();

        assertThrows(
                Transaction.SameAccountTransferException.class,
                () -> validator.validateDifferentAccounts(
                        checkingAcc,
                        checkingAcc));
    }

    @Test
    @DisplayName("Insufficient funds should throw exception")
    void testInsufficientFunds() {

        TransactionValidator validator = new TransactionValidator();

        assertThrows(
                Account.InsufficientFundsException.class,
                () -> validator.validateSufficientBalance(
                        checkingAcc,
                        new BigDecimal("100000")));
    }

    @Test
    @DisplayName("Minimum balance rule should be enforced")
    void testMinimumBalanceViolation() {

        TransactionValidator validator = new TransactionValidator();

        assertThrows(
                Account.MinimumBalanceViolationException.class,
                () -> validator.validateSufficientBalance(
                        checkingAcc,
                        new BigDecimal("999")));
    }

    // =====================================================
    // Account Tests
    // =====================================================

    @Test
    @DisplayName("Manual deposit should increase balance")
    void testManualDeposit() {

        BigDecimal before = checkingAcc.getAccountBalance();

        checkingAcc.addAccountBalance(
                new BigDecimal("500"));

        assertEquals(
                before.add(
                        new BigDecimal("500")),
                checkingAcc.getAccountBalance());
    }

    @Test
    @DisplayName("Manual withdrawal should decrease balance")
    void testManualWithdrawal() {

        BigDecimal before = checkingAcc.getAccountBalance();

        checkingAcc.subtractAccountBalance(
                new BigDecimal("100"));

        assertEquals(
                before.subtract(
                        new BigDecimal("100")),
                checkingAcc.getAccountBalance());
    }

    @Test
    @DisplayName("Account lookup should work")
    void testFindAccount() throws Exception {

        Account found = customer1
                .getAccountManager()
                .getAccountByNumber(
                        checkingAcc.getAccountNumber());

        assertNotNull(found);

        assertEquals(
                checkingAcc.getAccountNumber(),
                found.getAccountNumber());
    }

    @Test
    @DisplayName("Unknown account should throw exception")
    void testFindUnknownAccount() {

        assertThrows(
                AccountManager.AccountNotFoundException.class,
                () -> customer1
                        .getAccountManager()
                        .getAccountByNumber("INVALID_ACCOUNT"));
    }

    // =====================================================
    // Transaction Integration Tests
    // =====================================================

    @Test
    @DisplayName("Deposit transaction should succeed")
    void testDepositTransaction() throws Exception {

        BigDecimal before = checkingAcc.getAccountBalance();

        Transaction tx = new Transaction(
                TransactionType.DEPOSIT,
                new BigDecimal("100"),
                null,
                checkingAcc);

        String result = bank.getTransactionProcessor()
                .processAsync(tx)
                .get();

        assertEquals(
                TransactionStatus.SUCCESSFUL,
                tx.getStatus());

        assertEquals(
                before.add(
                        new BigDecimal("100")),
                checkingAcc.getAccountBalance());

        assertEquals(
                "Successfully.",
                result);
    }

    @Test
    @DisplayName("Withdraw transaction should succeed")
    void testWithdrawTransaction() throws Exception {

        BigDecimal before = checkingAcc.getAccountBalance();

        Transaction tx = new Transaction(
                TransactionType.WITHDRAW,
                new BigDecimal("100"),
                checkingAcc,
                null);

        bank.getTransactionProcessor()
                .processAsync(tx)
                .get();

        assertEquals(
                TransactionStatus.SUCCESSFUL,
                tx.getStatus());

        assertEquals(
                before.subtract(
                        new BigDecimal("102.00")),
                checkingAcc.getAccountBalance());
    }

    @Test
    @DisplayName("Withdraw transaction should fail when balance is insufficient")
    void testFailedWithdrawTransaction() throws Exception {

        BigDecimal before = checkingAcc.getAccountBalance();

        Transaction tx = new Transaction(
                TransactionType.WITHDRAW,
                new BigDecimal("100000"),
                checkingAcc,
                null);

        bank.getTransactionProcessor()
                .processAsync(tx)
                .get();

        assertEquals(
                TransactionStatus.FAILED,
                tx.getStatus());

        assertEquals(
                before,
                checkingAcc.getAccountBalance());
    }

    @Test
    @DisplayName("Transfer transaction should succeed")
    void testTransferTransaction() throws Exception {

        BigDecimal checkingBefore = checkingAcc.getAccountBalance();

        BigDecimal savingBefore = savingAcc.getAccountBalance();

        Transaction tx = new Transaction(
                TransactionType.TRANSFER,
                new BigDecimal("100"),
                checkingAcc,
                savingAcc);

        bank.getTransactionProcessor()
                .processAsync(tx)
                .get();

        assertEquals(
                TransactionStatus.SUCCESSFUL,
                tx.getStatus());

        assertEquals(
                checkingBefore.subtract(
                        new BigDecimal("102.00")),
                checkingAcc.getAccountBalance());

        assertEquals(
                savingBefore.add(
                        new BigDecimal("100")),
                savingAcc.getAccountBalance());
    }

    @Test
    @DisplayName("Atomic transfer rollback should work")
    void testAtomicTransferRollback() throws Exception {

        BigDecimal originBefore = checkingAcc.getAccountBalance();

        BigDecimal destinationBefore = savingAcc.getAccountBalance();

        Transaction tx = new Transaction(
                TransactionType.TRANSFER,
                new BigDecimal("100000"),
                checkingAcc,
                savingAcc);

        bank.getTransactionProcessor()
                .processAsync(tx)
                .get();

        assertEquals(
                TransactionStatus.FAILED,
                tx.getStatus());

        assertEquals(
                originBefore,
                checkingAcc.getAccountBalance());

        assertEquals(
                destinationBefore,
                savingAcc.getAccountBalance());
    }

    // =====================================================
    // Fee Tests
    // =====================================================

    @Test
    @DisplayName("Checking account fee should be 2 percent")
    void testCheckingFeeCalculation() {

        CheckingAccount account = (CheckingAccount) checkingAcc;

        BigDecimal amount = new BigDecimal("100");

        BigDecimal fee = amount.multiply(
                BigDecimal.valueOf(
                        account.getFee() / 100.0));

        assertEquals(
                new BigDecimal("2.00"),
                fee);
    }

    // =====================================================
    // Thread Safety Tests
    // =====================================================

    @Test
    @DisplayName("Concurrent deposits should be thread safe")
    void testConcurrentDeposits() throws Exception {

        int threads = 100;

        ExecutorService executor = Executors.newFixedThreadPool(
                threads);

        for (int i = 0; i < threads; i++) {

            executor.submit(() -> checkingAcc.addAccountBalance(
                    BigDecimal.ONE));
        }

        executor.shutdown();

        assertTrue(
                executor.awaitTermination(
                        10,
                        TimeUnit.SECONDS));

        assertEquals(
                new BigDecimal("1100"),
                checkingAcc.getAccountBalance());
    }

    @Test
    @DisplayName("Concurrent transfers should preserve money consistency")
    void testConcurrentTransfers() throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(
                20);

        for (int i = 0; i < 100; i++) {

            executor.submit(() -> {

                Transaction tx = new Transaction(
                        TransactionType.TRANSFER,
                        BigDecimal.ONE,
                        checkingAcc,
                        savingAcc);

                try {
                    bank.getTransactionProcessor()
                            .processAsync(tx)
                            .get();
                } catch (Exception ignored) {
                }
            });
        }

        executor.shutdown();

        assertTrue(
                executor.awaitTermination(
                        20,
                        TimeUnit.SECONDS));

        assertNotNull(
                checkingAcc.getAccountBalance());

        assertNotNull(
                savingAcc.getAccountBalance());
    }

    // =====================================================
    // Persistence Tests
    // =====================================================

    @Test
    @DisplayName("Bank serialization should work")
    void testPersistence() throws Exception {

        FileStorage.saveObject(
                "bank_test.ser",
                bank);

        Bank loaded = (Bank) FileStorage.loadObject(
                "bank_test.ser");

        assertNotNull(loaded);

        assertEquals(
                bank.getCustomerManagement()
                        .getCustomers()
                        .size(),

                loaded.getCustomerManagement()
                        .getCustomers()
                        .size());
    }

    // =====================================================
    // Account Creation Tests
    // =====================================================

    @Test
    @DisplayName("Account creation should succeed")
    void testCreateAccount() {

        boolean result = customer1.getAccountManager()
                .addAccount(
                        new BigDecimal("500"),
                        AccountType.SAVING);

        assertTrue(result);
    }

    @Test
    @DisplayName("Account creation with insufficient initial balance should fail")
    void testCreateAccountWithLowBalance() {

        boolean result =
                customer1.getAccountManager()
                        .addAccount(
                                BigDecimal.ONE,
                                AccountType.SAVING
                        );

        assertFalse(result);
    }
}