package com.example.expenseapp.repository;

import com.example.expenseapp.model.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest // Focuses on JPA components
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // Use actual DB configured in application.properties
@ComponentScan(basePackages = "com.example.expenseapp.repository") // Ensure repository is scanned
@ActiveProfiles("test") // Optional: if you have specific test profiles
class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository transactionRepository;

    private final LocalDate date1 = LocalDate.of(2026, 3, 14);
    private final LocalDate date2 = LocalDate.of(2026, 3, 15);
    private final BigDecimal debit1 = new BigDecimal("1500.50");
    private final BigDecimal credit1 = BigDecimal.ZERO;
    private final BigDecimal debit2 = BigDecimal.ZERO;
    private final BigDecimal credit2 = new BigDecimal("2500.00");
    private final String particulars1 = "Groceries";
    private final String particulars2 = "Utilities";

    @BeforeEach
    void setUp() {
        // Clean up the database before each test to ensure test isolation
        transactionRepository.deleteAll();
    }

    // Helper to create a transaction for testing
    private Transaction createTestTransaction(LocalDate transactionDate, String particulars, BigDecimal debit, BigDecimal credit) {
        Transaction t = new Transaction();
        t.setTransactionDate(transactionDate);
        t.setValueDate(transactionDate); // For simplicity in tests
        t.setParticulars(particulars);
        t.setMerchant(extractMerchantFromParticulars(particulars)); // Extract merchant from particulars
        t.setDebit(debit);
        t.setCredit(credit);
        t.setBalance(debit.add(credit)); // Simplified balance for test
        t.setImportBatchId(java.util.UUID.randomUUID().toString());
        t.setCreatedAt(LocalDateTime.now());
        return t;
    }

    // Helper to extract merchant from particulars (mimics service logic)
    private String extractMerchantFromParticulars(String particulars) {
        if (particulars == null || particulars.trim().isEmpty()) {
            return "UNKNOWN";
        }
        try {
            String[] segments = particulars.split("/");
            if (segments.length >= 4) {
                String merchant = segments[3].trim();
                return merchant.isEmpty() ? "UNKNOWN" : merchant;
            }
            return "UNKNOWN";
        } catch (Exception e) {
            return "UNKNOWN";
        }
    }

    @Test
    void saveAndFindTransaction() {
        Transaction transaction = createTestTransaction(date1, particulars1, debit1, credit1);
        Transaction savedTransaction = transactionRepository.save(transaction);

        assertNotNull(savedTransaction.getId());
        assertEquals(date1, savedTransaction.getTransactionDate());
        assertEquals(particulars1, savedTransaction.getParticulars());
        assertEquals(debit1, savedTransaction.getDebit());
    }

    @Test
    void existsByIdentifier_shouldReturnTrueIfTransactionExists() {
        Transaction transaction = createTestTransaction(date1, particulars1, debit1, credit1);
        transactionRepository.save(transaction);

        boolean exists = transactionRepository.existsByIdentifier(date1, particulars1, debit1, credit1);
        assertTrue(exists);
    }

    @Test
    void existsByIdentifier_shouldReturnFalseIfTransactionDoesNotExist() {
        // Save a different transaction
        Transaction otherTransaction = createTestTransaction(date2, particulars2, debit2, credit2);
        transactionRepository.save(otherTransaction);

        // Check for a transaction that is not in the database
        boolean exists = transactionRepository.existsByIdentifier(date1, particulars1, debit1, credit1);
        assertFalse(exists);
    }

    @Test
    void findByYearAndMonth_shouldReturnTransactionsForGivenMonth() {
        // Save transactions for March 2026
        Transaction t1 = createTestTransaction(date1, particulars1, debit1, credit1); // March 14
        Transaction t2 = createTestTransaction(date2, particulars2, debit2, credit2); // March 15
        transactionRepository.save(t1);
        transactionRepository.save(t2);

        // Save a transaction for a different month
        Transaction t3 = createTestTransaction(LocalDate.of(2026, 4, 1), "Rent", new BigDecimal("10000.00"), BigDecimal.ZERO);
        transactionRepository.save(t3);

        List<Transaction> marchTransactions = transactionRepository.findByYearAndMonth(2026, 3);

        assertNotNull(marchTransactions);
        assertEquals(2, marchTransactions.size());
        assertTrue(marchTransactions.stream().anyMatch(t -> t.getParticulars().equals(particulars1)));
        assertTrue(marchTransactions.stream().anyMatch(t -> t.getParticulars().equals(particulars2)));
    }

    @Test
    void findByYearAndMonth_shouldReturnEmptyListIfNoTransactionsForMonth() {
        // Save a transaction for March 2026
        Transaction t1 = createTestTransaction(date1, particulars1, debit1, credit1);
        transactionRepository.save(t1);

        // Query for April 2026
        List<Transaction> aprilTransactions = transactionRepository.findByYearAndMonth(2026, 4);

        assertNotNull(aprilTransactions);
        assertTrue(aprilTransactions.isEmpty());
    }

    @Test
    void deleteAllTransactions() {
        // Save some transactions
        Transaction t1 = createTestTransaction(date1, particulars1, debit1, credit1);
        Transaction t2 = createTestTransaction(date2, particulars2, debit2, credit2);
        transactionRepository.save(t1);
        transactionRepository.save(t2);

        assertEquals(2, transactionRepository.count());

        transactionRepository.deleteAll();

        assertEquals(0, transactionRepository.count());
    }
}
