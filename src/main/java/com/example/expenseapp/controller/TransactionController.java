package com.example.expenseapp.controller;

import com.example.expenseapp.dto.TransactionDto;
import com.example.expenseapp.model.Transaction;
import com.example.expenseapp.service.TransactionService;
import com.example.expenseapp.service.CategoryService;
import com.example.expenseapp.dto.CategorySummaryDto;
import com.example.expenseapp.util.DtoMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private CategoryService categoryService;

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    @io.swagger.v3.oas.annotations.Operation(summary = "Upload an Excel file containing transaction data.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(mediaType = "multipart/form-data",
                            schema = @Schema(type = "object", allowableValues = "file"))))
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            List<Transaction> transactions = transactionService.processExcelUpload(file);
            java.util.List<com.example.expenseapp.dto.TransactionDto> transactionDtos = transactions.stream()
                    .map(com.example.expenseapp.util.DtoMapper::toTransactionDto)
                    .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(transactionDtos);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing file: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // GET /api/transactions/monthly - retrieves ALL transactions for a specific month and year
    @GetMapping("/monthly")
    public ResponseEntity<?> getTransactionsForMonth(
            @RequestParam(name = "year") int year,
            @RequestParam(name = "month") int month) {
        try {
            // Fetch the list of transactions for the specified month and year
            java.util.List<com.example.expenseapp.dto.TransactionDto> transactionDtos = transactionService.getTransactionsByMonthDto(year, month);
            return ResponseEntity.ok(transactionDtos);
        } catch (Exception e) {
            // Log the exception properly in a real application
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error retrieving transactions for month: " + e.getMessage());
        }
    }

    // Endpoint to get the monthly summary (total debit/credit) - still useful for dashboard cards
    @GetMapping("/monthly/summary")
    public ResponseEntity<?> getMonthlySummary(
            @RequestParam(name = "year") int year,
            @RequestParam(name = "month") int month) {
        try {
            Map<String, BigDecimal> summary = transactionService.getMonthlySummary(year, month);
            return ResponseEntity.ok(summary);
        } catch (Exception e) {
            // Log the exception properly in a real application
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error retrieving monthly summary: " + e.getMessage());
        }
    }

    // GET /api/transactions/monthly/category-summary - get category-wise breakdown for a specific month and year
    @GetMapping("/monthly/category-summary")
    public ResponseEntity<?> getCategoryWiseSummary(
            @RequestParam(name = "year") int year,
            @RequestParam(name = "month") int month) {
        try {
            List<CategorySummaryDto> summary = transactionService.getCategoryWiseSummary(year, month);
            return ResponseEntity.ok(summary);
        } catch (Exception e) {
            // Log the exception properly in a real application
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error retrieving category-wise summary: " + e.getMessage());
        }
    }

    // DELETE /api/transactions/month - clears all transactions for a specific month and year
    @DeleteMapping("/month")
    public ResponseEntity<String> deleteTransactionsByMonth(
            @RequestParam(name = "year") int year,
            @RequestParam(name = "month") int month) {
        try {
            transactionService.deleteTransactionsByMonth(year, month);
            return ResponseEntity.ok("Transactions for " + year + "-" + month + " deleted successfully.");
        } catch (Exception e) {
            // Log the exception properly in a real application
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error deleting transactions for month: " + e.getMessage());
        }
    }

    // DELETE /api/transactions - clears all transactions
    @DeleteMapping
    public ResponseEntity<String> deleteAllTransactions() {
        try {
            transactionService.deleteAllTransactions();
            return ResponseEntity.ok("All transactions deleted successfully.");
        } catch (Exception e) {
            // Log the exception properly in a real application
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error deleting transactions: " + e.getMessage());
        }
    }

    // POST /api/transactions/{id}/category - assign category to transaction
    @PostMapping("/{id}/category")
    public ResponseEntity<?> assignCategoryToTransaction(
            @PathVariable Long id,
            @RequestBody Map<String, Long> request) {
        try {
            Long categoryId = request.get("categoryId");
            if (categoryId == null) {
                return ResponseEntity.badRequest().body("Category ID is required.");
            }
            Transaction transaction = categoryService.assignCategoryToTransaction(id, categoryId);
            TransactionDto dto = DtoMapper.toTransactionDto(transaction);
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error assigning category: " + e.getMessage());
        }
    }
}
