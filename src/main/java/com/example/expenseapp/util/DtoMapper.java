package com.example.expenseapp.util;

import com.example.expenseapp.dto.CategoryDto;
import com.example.expenseapp.dto.TransactionDto;
import com.example.expenseapp.model.Category;
import com.example.expenseapp.model.MerchantCategory;
import com.example.expenseapp.model.Transaction;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class DtoMapper {

    public static CategoryDto toCategoryDto(Category category, List<String> merchants) {
        if (category == null) {
            return null;
        }

        CategoryDto dto = new CategoryDto();
        dto.setId(category.getId());
        dto.setCategoryName(category.getCategoryName());
        dto.setMerchants(merchants == null ? Collections.emptyList() : merchants);
        dto.setCreatedAt(category.getCreatedAt());

        return dto;
    }

    public static TransactionDto toTransactionDto(Transaction transaction, CategoryDto categoryDto) {
        if (transaction == null) {
            return null;
        }

        TransactionDto dto = new TransactionDto();
        dto.setId(transaction.getId());
        dto.setTransactionDate(transaction.getTransactionDate());
        dto.setValueDate(transaction.getValueDate());
        dto.setParticulars(transaction.getParticulars());
        dto.setMerchant(transaction.getMerchant());
        dto.setCategory(categoryDto);
        dto.setChequeNo(transaction.getChequeNo());
        dto.setDebit(transaction.getDebit());
        dto.setCredit(transaction.getCredit());
        dto.setBalance(transaction.getBalance());
        dto.setImportBatchId(transaction.getImportBatchId());
        dto.setCreatedAt(transaction.getCreatedAt());

        return dto;
    }

    public static TransactionDto toTransactionDto(Transaction transaction) {
        if (transaction == null) {
            return null;
        }

        CategoryDto categoryDto = null;
        if (transaction.getCategory() != null) {
            List<String> merchantNames = transaction.getCategory().getMerchants() == null
                    ? Collections.emptyList()
                    : transaction.getCategory().getMerchants().stream()
                            .map(MerchantCategory::getMerchant)
                            .collect(Collectors.toList());

            categoryDto = toCategoryDto(transaction.getCategory(), merchantNames);
        }

        return toTransactionDto(transaction, categoryDto);
    }
}
