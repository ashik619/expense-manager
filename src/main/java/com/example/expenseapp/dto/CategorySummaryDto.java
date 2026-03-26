package com.example.expenseapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategorySummaryDto {
    private String categoryName;
    private BigDecimal totalDebit;
    private BigDecimal totalCredit;
    private Long transactionCount;
}
