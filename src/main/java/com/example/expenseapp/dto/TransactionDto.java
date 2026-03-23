package com.example.expenseapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDto {
    private Long id;
    private LocalDate transactionDate;
    private LocalDate valueDate;
    private String particulars;
    private String merchant;
    private CategoryDto category;
    private String chequeNo;
    private BigDecimal debit;
    private BigDecimal credit;
    private BigDecimal balance;
    private String importBatchId;
    private LocalDateTime createdAt;
}
