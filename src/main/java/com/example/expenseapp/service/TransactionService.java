package com.example.expenseapp.service;

import com.example.expenseapp.model.Transaction;
import com.example.expenseapp.repository.TransactionRepository;
import com.example.expenseapp.dto.CategorySummaryDto;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired(required = false)
    private CategoryService categoryService;

    private static final String SHEET_NAME = "Account Statement";
    private static final int DATA_START_ROW = 21; // 0-indexed, so row 22 is index 21

    // Column indices (0-indexed)
    private static final int TRANSACTION_DATE_COL = 0;
    private static final int VALUE_DATE_COL = 1;
    private static final int PARTICULARS_COL = 2;
    private static final int CHEQUE_NO_COL = 3;
    private static final int DEBIT_COL = 4;
    private static final int CREDIT_COL = 5;
    private static final int BALANCE_COL = 6;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

    public List<Transaction> processExcelUpload(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty.");
        }

        List<Transaction> transactionsToSave = new ArrayList<>();
        String currentImportBatchId = UUID.randomUUID().toString(); // Unique ID for this upload batch

        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {

            Sheet sheet = workbook.getSheet(SHEET_NAME);
            if (sheet == null) {
                throw new IllegalArgumentException("Sheet named '" + SHEET_NAME + "' not found.");
            }

            Set<String> transactionIdentifiersInBatch = new HashSet<>(); // Track identifiers within the current upload batch

            for (int i = DATA_START_ROW; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Cell transactionDateCell = row.getCell(TRANSACTION_DATE_COL);
                if (transactionDateCell == null || transactionDateCell.getCellType() == CellType.BLANK) {
                    continue; // Skip empty rows or rows without a transaction date
                }

                Transaction transaction = new Transaction();
                transaction.setImportBatchId(currentImportBatchId);
                transaction.setCreatedAt(LocalDateTime.now());

                try {
                    transaction.setTransactionDate(parseDate(row.getCell(TRANSACTION_DATE_COL)));
                    transaction.setValueDate(parseDate(row.getCell(VALUE_DATE_COL)));
                    transaction.setParticulars(getStringValue(row.getCell(PARTICULARS_COL)));
                    transaction.setMerchant(extractMerchantFromParticulars(transaction.getParticulars()));
                    transaction.setChequeNo(getStringValue(row.getCell(CHEQUE_NO_COL)));
                    transaction.setDebit(getBigDecimalValue(row.getCell(DEBIT_COL)));
                    transaction.setCredit(getBigDecimalValue(row.getCell(CREDIT_COL)));
                    transaction.setBalance(getBigDecimalValue(row.getCell(BALANCE_COL)));

                    String transactionIdentifier = getTransactionIdentifier(transaction);

                    if (transactionRepository.existsByIdentifier(transaction.getTransactionDate(), transaction.getParticulars(), transaction.getDebit(), transaction.getCredit())) {
                        System.out.println("Skipping duplicate transaction (DB check): " + transactionIdentifier);
                        continue;
                    }

                    if (!transactionIdentifiersInBatch.add(transactionIdentifier)) {
                        System.out.println("Skipping duplicate transaction (batch check): " + transactionIdentifier);
                        continue;
                    }
                    transactionsToSave.add(transaction);

                } catch (Exception e) {
                    System.err.println("Error processing row " + (i + 1) + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new IOException("Error reading Excel file: " + e.getMessage());
        }

        List<Transaction> savedTransactions = transactionRepository.saveAll(transactionsToSave);

        // Categorize transactions if CategoryService is available
        if (categoryService != null) {
            for (Transaction transaction : savedTransactions) {
                categoryService.categorizeTransaction(transaction);
            }
        }

        return savedTransactions;
    }

    public List<Transaction> getTransactionsByMonth(int year, int month) {
        return transactionRepository.findByYearAndMonth(year, month);
    }

    public java.util.List<com.example.expenseapp.dto.TransactionDto> getTransactionsByMonthDto(int year, int month) {
        return getTransactionsByMonth(year, month).stream()
                .map(com.example.expenseapp.util.DtoMapper::toTransactionDto)
                .collect(java.util.stream.Collectors.toList());
    }

    public Map<String, BigDecimal> getMonthlySummary(int year, int month) {
        Map<String, BigDecimal> summary = new HashMap<>();
        
        var result = transactionRepository.getMonthlySummaryOptimized(year, month);
        if (result.isPresent()) {
            var tuple = result.get();
            BigDecimal totalDebit = tuple.get(0, BigDecimal.class);
            BigDecimal totalCredit = tuple.get(1, BigDecimal.class);
            summary.put("totalDebit", totalDebit != null ? totalDebit : BigDecimal.ZERO);
            summary.put("totalCredit", totalCredit != null ? totalCredit : BigDecimal.ZERO);
        } else {
            summary.put("totalDebit", BigDecimal.ZERO);
            summary.put("totalCredit", BigDecimal.ZERO);
        }
        
        return summary;
    }

    public List<CategorySummaryDto> getCategoryWiseSummary(int year, int month) {
        return transactionRepository.getCategoryWiseSummary(year, month);
    }

    @Transactional
    public void deleteTransactionsByMonth(int year, int month) {
        transactionRepository.deleteByYearAndMonth(year, month);
    }

    public void deleteAllTransactions() {
        transactionRepository.deleteAll();
    }

    private LocalDate parseDate(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING:
                try {
                    return LocalDate.parse(cell.getStringCellValue(), DATE_FORMATTER);
                } catch (DateTimeParseException e) {
                    if (DateUtil.isCellDateFormatted(cell)) {
                        return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                    }
                    throw new IllegalArgumentException("Failed to parse date string: " + cell.getStringCellValue() + " on cell " + cell.getAddress());
                }
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                }
                throw new IllegalArgumentException("Expected date format, but found numeric: " + cell.getNumericCellValue() + " on cell " + cell.getAddress());
            default:
                throw new IllegalArgumentException("Unsupported cell type for date: " + cell.getCellType() + " on cell " + cell.getAddress());
        }
    }

    private String getStringValue(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                return String.valueOf((long) cell.getNumericCellValue());
            case BLANK:
                return null;
            default:
                // This line had the illegal escape character issue: cell.toString().trim();
                // No actual escape character was present, but it's where the compiler flagged an issue.
                // Ensuring it's correctly formed.
                return cell.toString().trim();
        }
    }

    private String getTransactionIdentifier(Transaction transaction) {
        String particulars = transaction.getParticulars() == null ? "null" : transaction.getParticulars().trim();
        String debit = transaction.getDebit() == null ? "0.00" : transaction.getDebit().toPlainString();
        String credit = transaction.getCredit() == null ? "0.00" : transaction.getCredit().toPlainString();

        // Corrected string concatenation to avoid potential issues with special characters or improper escaping
        return transaction.getTransactionDate().toString() + "|" +
               particulars + "|" +
               debit + "|" +
               credit;
    }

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
            System.err.println("Error extracting merchant from particulars: " + particulars + " - " + e.getMessage());
            return "UNKNOWN";
        }
    }

    private BigDecimal getBigDecimalValue(Cell cell) {
        if (cell == null) return BigDecimal.ZERO;
        switch (cell.getCellType()) {
            case NUMERIC:
                return BigDecimal.valueOf(cell.getNumericCellValue());
            case STRING:
                try {
                    String stringValue = cell.getStringCellValue().trim().replaceAll("[^0-9\\.-]", "");
                    if (stringValue.isEmpty()) return BigDecimal.ZERO;
                    return new BigDecimal(stringValue);
                } catch (NumberFormatException e) {
                    System.err.println("Could not parse BigDecimal from string: " + cell.getStringCellValue());
                    return BigDecimal.ZERO;
                }
            case BLANK:
                return BigDecimal.ZERO;
            default:
                return BigDecimal.ZERO;
        }
    }
}