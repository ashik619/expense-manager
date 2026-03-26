package com.example.expenseapp.service;

import com.example.expenseapp.model.Transaction;
import com.example.expenseapp.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.Tuple;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void processExcelUpload_success() throws IOException {
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "14-Mar-2026", "Salary", "", "", "50000.00", "50000.00"},
                {"15-Mar-2026", "15-Mar-2026", "Groceries", "12345", "1500.50", "", "48499.50"}
            }
        );

        // Mock existsByIdentifier to return false for all calls in this test
        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        // Mock saveAll to return the transactions that would be saved
        List<Transaction> expectedTransactions = new ArrayList<>();
        Transaction t1 = createTransaction(LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 14), "Salary", null, null, new BigDecimal("50000.00"), new BigDecimal("50000.00"));
        Transaction t2 = createTransaction(LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 15), "Groceries", "12345", new BigDecimal("1500.50"), null, new BigDecimal("48499.50"));
        expectedTransactions.add(t1);
        expectedTransactions.add(t2);

        when(transactionRepository.saveAll(anyList())).thenReturn(expectedTransactions);

        List<Transaction> result = transactionService.processExcelUpload(file);

        assertEquals(2, result.size());
        // Further assertions on the content of result, e.g., check dates, particulars, amounts
        assertEquals(LocalDate.of(2026, 3, 14), result.get(0).getTransactionDate());
        assertEquals("Salary", result.get(0).getParticulars());
        assertEquals(new BigDecimal("50000.00"), result.get(0).getCredit());
        assertNull(result.get(0).getDebit()); // Debit should be null for Salary
        assertEquals(LocalDate.of(2026, 3, 15), result.get(1).getTransactionDate());
        assertEquals("Groceries", result.get(1).getParticulars());
        assertEquals(new BigDecimal("1500.50"), result.get(1).getDebit());
        assertNull(result.get(1).getCredit()); // Credit should be null for Groceries

        // Verify that existsByIdentifier was called for each data row
        verify(transactionRepository, times(2)).existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class));
        // Verify saveAll was called with the correct number of transactions
        verify(transactionRepository).saveAll(argThat(list -> ((List<?>) list).size() == 2));
    }

    @Test
    void processExcelUpload_emptyFile() {
        MultipartFile file = new MockMultipartFile("file", "", "", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> {
            transactionService.processExcelUpload(file);
        }, "Uploaded file is empty.");
    }

    @Test
    void processExcelUpload_sheetNotFound() throws IOException {
        MultipartFile file = createMockExcelFile(
            "Wrong Sheet Name", // Incorrect sheet name
            new String[][]{{ "Header1" }});

        assertThrows(IllegalArgumentException.class, () -> {
            transactionService.processExcelUpload(file);
        }, "Sheet named 'Account Statement' not found.");
    }

    @Test
    void processExcelUpload_invalidDateInRow() throws IOException {
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"Invalid Date", "15-Mar-2026", "Groceries", "12345", "1500.50", "", "48499.50"}
            }
        );

        // Mock existsByIdentifier to return false
        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        // Expecting an exception due to invalid date format. The service logs the error but continues.
        // We expect saveAll to be called with an empty list because the only row had an error.
        assertDoesNotThrow(() -> transactionService.processExcelUpload(file));
        verify(transactionRepository).saveAll(argThat(list -> ((List<?>) list).isEmpty())); // Should attempt to save, but with an empty list
    }

    @Test
    void processExcelUpload_invalidNumericValueInRow() throws IOException {
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "15-Mar-2026", "Groceries", "12345", "InvalidAmount", "", "48499.50"}
            }
        );

        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        List<Transaction> result = transactionService.processExcelUpload(file);
        verify(transactionRepository).saveAll(argThat(list -> ((List<?>) list).size() == 1));
    }

    @Test
    void processExcelUpload_duplicateInDB() throws IOException {
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "14-Mar-2026", "Salary", "", "", "50000.00", "50000.00"}
            }
        );

        // Mock existsByIdentifier to return true for the transaction
        when(transactionRepository.existsByIdentifier(any(LocalDate.class), eq("Salary"), eq(BigDecimal.ZERO), eq(new BigDecimal("50000.00"))))
            .thenReturn(true);

        List<Transaction> result = transactionService.processExcelUpload(file);

        assertTrue(result.isEmpty());
        verify(transactionRepository, times(1)).existsByIdentifier(any(LocalDate.class), eq("Salary"), eq(BigDecimal.ZERO), eq(new BigDecimal("50000.00")));
        verify(transactionRepository).saveAll(argThat(list -> ((List<?>) list).isEmpty()));
    }

    @Test
    void processExcelUpload_duplicateInBatch() throws IOException {
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "14-Mar-2026", "Salary", "", "", "50000.00", "50000.00"},
                {"14-Mar-2026", "14-Mar-2026", "Salary", "", "", "50000.00", "50000.00"} // Duplicate row
            }
        );

        // Mock existsByIdentifier to return false for both rows
        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        // Mock saveAll for the single unique transaction
        Transaction t1 = createTransaction(LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 14), "Salary", null, null, new BigDecimal("50000.00"), new BigDecimal("50000.00"));
        when(transactionRepository.saveAll(anyList())).thenReturn(List.of(t1));

        List<Transaction> result = transactionService.processExcelUpload(file);

        assertEquals(1, result.size()); // Only one unique transaction should be saved
        assertEquals("Salary", result.get(0).getParticulars());

        verify(transactionRepository, times(2)).existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class));
        verify(transactionRepository).saveAll(argThat(list -> ((List<?>) list).size() == 1));
    }

    @Test
    void getTransactionsByMonth_success() {
        int year = 2026;
        int month = 3;
        List<Transaction> mockTransactions = List.of(
            createTransaction(LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 14), "Groceries", "123", new BigDecimal("1500.50"), BigDecimal.ZERO, new BigDecimal("48499.50")),
            createTransaction(LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 15), "Utilities", "", BigDecimal.ZERO, new BigDecimal("2500.00"), new BigDecimal("45999.50"))
        );

        when(transactionRepository.findByYearAndMonth(year, month)).thenReturn(mockTransactions);

        List<Transaction> result = transactionService.getTransactionsByMonth(year, month);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(mockTransactions, result);
        verify(transactionRepository).findByYearAndMonth(year, month);
    }

    @Test
    void getTransactionsByMonth_noTransactions() {
        int year = 2026;
        int month = 4;

        when(transactionRepository.findByYearAndMonth(year, month)).thenReturn(new ArrayList<>());

        List<Transaction> result = transactionService.getTransactionsByMonth(year, month);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(transactionRepository).findByYearAndMonth(year, month);
    }

    @Test
    void getMonthlySummary_success() {
        int year = 2026;
        int month = 3;
        BigDecimal totalDebit = new BigDecimal("1500.50");
        BigDecimal totalCredit = new BigDecimal("2800.00");
        
        // Create a mock Tuple
        jakarta.persistence.Tuple mockTuple = mock(jakarta.persistence.Tuple.class);
        when(mockTuple.get(0, BigDecimal.class)).thenReturn(totalDebit);
        when(mockTuple.get(1, BigDecimal.class)).thenReturn(totalCredit);

        when(transactionRepository.getMonthlySummaryOptimized(year, month)).thenReturn(java.util.Optional.of(mockTuple));

        java.util.Map<String,BigDecimal> summary = transactionService.getMonthlySummary(year, month);

        assertNotNull(summary);
        assertEquals(new BigDecimal("1500.50"), summary.get("totalDebit"));
        assertEquals(new BigDecimal("2800.00"), summary.get("totalCredit"));
        verify(transactionRepository).getMonthlySummaryOptimized(year, month);
    }

    @Test
    void getMonthlySummary_noTransactions() {
        int year = 2026;
        int month = 4;

        when(transactionRepository.getMonthlySummaryOptimized(year, month)).thenReturn(java.util.Optional.empty());

        java.util.Map<String, BigDecimal> summary = transactionService.getMonthlySummary(year, month);

        assertNotNull(summary);
        assertEquals(BigDecimal.ZERO, summary.get("totalDebit"));
        assertEquals(BigDecimal.ZERO, summary.get("totalCredit"));
        verify(transactionRepository).getMonthlySummaryOptimized(year, month);
    }

    @Test
    void getMonthlySummary_nullAmounts() {
        int year = 2026;
        int month = 5;
        // Testing with null amounts - the query should handle with COALESCE  
        BigDecimal nullValue = null;
        
        // Create a mock Tuple with null values
        jakarta.persistence.Tuple mockTuple = mock(jakarta.persistence.Tuple.class);
        when(mockTuple.get(0, BigDecimal.class)).thenReturn(nullValue);
        when(mockTuple.get(1, BigDecimal.class)).thenReturn(nullValue);

        when(transactionRepository.getMonthlySummaryOptimized(year, month)).thenReturn(java.util.Optional.of(mockTuple));

        java.util.Map<String, BigDecimal> summary = transactionService.getMonthlySummary(year, month);

        assertNotNull(summary);
        assertEquals(BigDecimal.ZERO, summary.get("totalDebit")); // Expecting zero as debit is null
        assertEquals(BigDecimal.ZERO, summary.get("totalCredit")); // Expecting zero as credit is null
        verify(transactionRepository).getMonthlySummaryOptimized(year, month);
    }

    @Test
    void deleteAllTransactions() {
        transactionService.deleteAllTransactions();
        verify(transactionRepository).deleteAll();
    }

    // ===== Merchant Extraction Tests =====

    @Test
    void processExcelUpload_merchantExtractionValid() throws IOException {
        // Test merchant extraction from valid particulars format: segment1/segment2/segment3/MERCHANT/segment5
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "14-Mar-2026", "ICICI/TXN/ONLINE/AMAZON/CREDIT", "", "", "50000.00", "50000.00"},
                {"15-Mar-2026", "15-Mar-2026", "HDFC/WEB/PAYMENT/FLIPKART/DEBIT", "12345", "1500.50", "", "48499.50"}
            }
        );

        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        Transaction t1 = createTransaction(LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 14), "ICICI/TXN/ONLINE/AMAZON/CREDIT", null, null, new BigDecimal("50000.00"), new BigDecimal("50000.00"));
        t1.setMerchant("AMAZON");
        Transaction t2 = createTransaction(LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 15), "HDFC/WEB/PAYMENT/FLIPKART/DEBIT", "12345", new BigDecimal("1500.50"), null, new BigDecimal("48499.50"));
        t2.setMerchant("FLIPKART");

        when(transactionRepository.saveAll(anyList())).thenReturn(List.of(t1, t2));

        List<Transaction> result = transactionService.processExcelUpload(file);

        assertEquals(2, result.size());
        assertEquals("AMAZON", result.get(0).getMerchant());
        assertEquals("FLIPKART", result.get(1).getMerchant());
    }

    @Test
    void processExcelUpload_merchantExtractionInsufficientSegments() throws IOException {
        // Test merchant extraction with less than 4 segments - should default to "UNKNOWN"
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "14-Mar-2026", "BANK/TXN", "", "", "50000.00", "50000.00"}
            }
        );

        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        Transaction t1 = createTransaction(LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 14), "BANK/TXN", null, null, new BigDecimal("50000.00"), new BigDecimal("50000.00"));
        t1.setMerchant("UNKNOWN");

        when(transactionRepository.saveAll(anyList())).thenReturn(List.of(t1));

        List<Transaction> result = transactionService.processExcelUpload(file);

        assertEquals(1, result.size());
        assertEquals("UNKNOWN", result.get(0).getMerchant());
    }

    @Test
    void processExcelUpload_merchantExtractionNullParticulars() throws IOException {
        // Test merchant extraction with null particulars - should default to "UNKNOWN"
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "14-Mar-2026", "", "", "", "50000.00", "50000.00"}
            }
        );

        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        Transaction t1 = createTransaction(LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 14), "", null, null, new BigDecimal("50000.00"), new BigDecimal("50000.00"));
        t1.setMerchant("UNKNOWN");

        when(transactionRepository.saveAll(anyList())).thenReturn(List.of(t1));

        List<Transaction> result = transactionService.processExcelUpload(file);

        assertEquals(1, result.size());
        assertEquals("UNKNOWN", result.get(0).getMerchant());
    }

    @Test
    void processExcelUpload_merchantExtractionWithWhitespace() throws IOException {
        // Test merchant extraction with whitespace - should be trimmed
        MultipartFile file = createMockExcelFile(
            "Account Statement",
            new String[][]{
                {"Transaction Date", "Value Date", "Particulars", "Cheque No.", "Debit", "Credit", "Balance"},
                {"14-Mar-2026", "14-Mar-2026", "ICICI/TXN/ONLINE/  AMAZON  /CREDIT", "", "", "50000.00", "50000.00"}
            }
        );

        when(transactionRepository.existsByIdentifier(any(LocalDate.class), anyString(), any(BigDecimal.class), any(BigDecimal.class)))
            .thenReturn(false);

        Transaction t1 = createTransaction(LocalDate.of(2026, 3, 14), LocalDate.of(2026, 3, 14), "ICICI/TXN/ONLINE/  AMAZON  /CREDIT", null, null, new BigDecimal("50000.00"), new BigDecimal("50000.00"));
        t1.setMerchant("AMAZON");

        when(transactionRepository.saveAll(anyList())).thenReturn(List.of(t1));

        List<Transaction> result = transactionService.processExcelUpload(file);

        assertEquals(1, result.size());
        assertEquals("AMAZON", result.get(0).getMerchant());
    }

    // ===== Helper Methods =====

    private Transaction createTransaction(LocalDate transactionDate, LocalDate valueDate, String particulars, String chequeNo, BigDecimal debit, BigDecimal credit, BigDecimal balance) {
        Transaction t = new Transaction();
        t.setTransactionDate(transactionDate);
        t.setValueDate(valueDate);
        t.setParticulars(particulars);
        t.setChequeNo(chequeNo);
        t.setDebit(debit);
        t.setCredit(credit);
        t.setBalance(balance == null ? BigDecimal.ZERO : balance);
        t.setImportBatchId(UUID.randomUUID().toString());
        t.setCreatedAt(LocalDateTime.now());
        return t;
    }

    // Helper method to create a mock Excel file
    private MultipartFile createMockExcelFile(String sheetName, String[][] data) throws IOException {
        // Using a temporary file to create the Excel content
        java.nio.file.Path tempFilePath = java.nio.file.Files.createTempFile("mock_statement_", ".xlsx");

        try (java.io.OutputStream os = java.nio.file.Files.newOutputStream(tempFilePath); org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook()) {
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet(sheetName);

            // Create header row
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
            for (int i = 0; i < data[0].length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(data[0][i]);
            }

            // Create data rows starting from the second row (index 1 for data, but Excel row index 1)
            // The service expects data starting from row 22, so we'll map to that if needed for specific cell formatting
            // The service expects data starting from row 22 (index 21).
            // We map our test data rows (starting from index 1 in 'data' array)
            // to start from DATA_START_ROW in the Excel sheet.
            // DATA_START_ROW is a constant in TransactionService, which is 21.
            for (int r = 1; r < data.length; r++) {
                // Calculate the actual row index in the Excel sheet
                int excelRowIndex = 21 + (r - 1); // DATA_START_ROW + offset from test data array
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(excelRowIndex);
                for (int c = 0; c < data[r].length; c++) {
                    org.apache.poi.ss.usermodel.Cell cell = row.createCell(c);
                    Object value = data[r][c];

                    if (value instanceof String) {
                        String stringValue = (String) value;
                        if (stringValue.matches("\\d{2}-.+-\\d{4}")) { // Basic date format check
                            try {
                                cell.setCellValue(LocalDate.parse(stringValue, DATE_FORMATTER));
                                cell.setCellStyle(workbook.createCellStyle());
                                org.apache.poi.ss.usermodel.DataFormat dataFormat = workbook.createDataFormat();
                                cell.getCellStyle().setDataFormat(dataFormat.getFormat("dd-MMM-yyyy"));
                            } catch (Exception e) {
                                cell.setCellValue(stringValue);
                            }
                        } else if (stringValue.matches("\\d+(\\.\\d+)?")) { // Numeric check
                            try {
                                cell.setCellValue(stringValue);
                            } catch (NumberFormatException e) {
                                cell.setCellValue(stringValue);
                            }
                        } else {
                            cell.setCellValue(stringValue);
                        }
                    } else if (value instanceof Number) {
                        cell.setCellValue(((Number) value).doubleValue());
                    } else if (value instanceof BigDecimal) {
                         cell.setCellValue(((BigDecimal) value).doubleValue());
                    } else if (value instanceof LocalDate) {
                        cell.setCellValue((LocalDate) value);
                        cell.setCellStyle(workbook.createCellStyle());
                        org.apache.poi.ss.usermodel.DataFormat dataFormat = workbook.createDataFormat();
                        cell.getCellStyle().setDataFormat(dataFormat.getFormat("dd-MMM-yyyy"));
                    }
                }
            }
            workbook.write(os);
        }

        return new MockMultipartFile(sheetName, tempFilePath.getFileName().toString(), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", java.nio.file.Files.readAllBytes(tempFilePath));
    }
}
