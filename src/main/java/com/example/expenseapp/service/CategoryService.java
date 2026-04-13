package com.example.expenseapp.service;

import com.example.expenseapp.dto.CategoryDto;
import com.example.expenseapp.model.Category;
import com.example.expenseapp.model.MerchantCategory;
import com.example.expenseapp.model.Transaction;
import com.example.expenseapp.repository.CategoryRepository;
import com.example.expenseapp.repository.MerchantCategoryRepository;
import com.example.expenseapp.repository.TransactionRepository;
import com.example.expenseapp.util.DtoMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private MerchantCategoryRepository merchantCategoryRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    /**
     * Create a new category with merchants and auto-categorize matching transactions.
     * Uses partial merchant matching: transaction merchant must contain category's merchant keyword.
     */
    @Transactional
    public Category createCategory(String categoryName, List<String> merchants) {
        // Check if category already exists
        if (categoryRepository.findByCategoryName(categoryName).isPresent()) {
            throw new IllegalArgumentException("Category '" + categoryName + "' already exists.");
        }

        // Create new category
        Category category = new Category();
        category.setCategoryName(categoryName);
        category.setCreatedAt(LocalDateTime.now());
        category = categoryRepository.save(category);

        // Add merchants to the category
        for (String merchant : merchants) {
            MerchantCategory merchantCategory = new MerchantCategory();
            merchantCategory.setCategory(category);
            merchantCategory.setMerchant(merchant.trim());
            merchantCategory.setCreatedAt(LocalDateTime.now());
            merchantCategoryRepository.save(merchantCategory);
        }

        // Auto-categorize existing transactions
        List<Transaction> uncategorizedTransactions = transactionRepository.findByNullCategory();
        for (Transaction transaction : uncategorizedTransactions) {
            categorizeTransaction(transaction);
        }

        return category;
    }

    /**
     * Update an existing category with new merchants and rescale transactions.
     */
    @Transactional
    public Category updateCategory(Long id, String categoryName, List<String> merchants) {
        Optional<Category> optionalCategory = categoryRepository.findById(id);
        if (optionalCategory.isEmpty()) {
            throw new IllegalArgumentException("Category not found with ID: " + id);
        }

        Category category = optionalCategory.get();

        // Check if another category with the same name exists
        Optional<Category> existingCategory = categoryRepository.findByCategoryName(categoryName);
        if (existingCategory.isPresent() && !existingCategory.get().getId().equals(id)) {
            throw new IllegalArgumentException("Category '" + categoryName + "' already exists.");
        }

        category.setCategoryName(categoryName);

        // Remove existing merchants and flush so the DB applies deletes before inserts
        merchantCategoryRepository.deleteByCategory(category);
        merchantCategoryRepository.flush();

        // Add new merchants
        for (String merchant : merchants) {
            MerchantCategory merchantCategory = new MerchantCategory();
            merchantCategory.setCategory(category);
            merchantCategory.setMerchant(merchant.trim());
            merchantCategory.setCreatedAt(LocalDateTime.now());
            merchantCategoryRepository.save(merchantCategory);
        }

        category = categoryRepository.save(category);

        // Rescale transactions - remove category from transactions that no longer match
        List<Transaction> categoryTransactions = transactionRepository.findByCategoryId(id);
        for (Transaction transaction : categoryTransactions) {
            if (!matchesCategory(transaction, category)) {
                transaction.setCategory(null);
                transactionRepository.save(transaction);
            }
        }

        // Auto-categorize uncategorized transactions
        List<Transaction> uncategorizedTransactions = transactionRepository.findByNullCategory();
        for (Transaction transaction : uncategorizedTransactions) {
            categorizeTransaction(transaction);
        }

        return category;
    }

    /**
     * Delete a category and remove it from all associated transactions.
     */
    @Transactional
    public void deleteCategory(Long id) {
        Optional<Category> optionalCategory = categoryRepository.findById(id);
        if (optionalCategory.isEmpty()) {
            throw new IllegalArgumentException("Category not found with ID: " + id);
        }

        Category category = optionalCategory.get();

        // Remove category from all transactions
        List<Transaction> categoryTransactions = transactionRepository.findByCategoryId(id);
        for (Transaction transaction : categoryTransactions) {
            transaction.setCategory(null);
            transactionRepository.save(transaction);
        }

        // Delete the category (merchants will be deleted via cascade)
        categoryRepository.delete(category);
    }

    /**
     * Assign a category to a transaction and add the transaction's merchant to the category if not already present.
     */
    @Transactional
    public Transaction assignCategoryToTransaction(Long transactionId, Long categoryId) {
        Optional<Transaction> optionalTransaction = transactionRepository.findById(transactionId);
        if (optionalTransaction.isEmpty()) {
            throw new IllegalArgumentException("Transaction not found with ID: " + transactionId);
        }

        Optional<Category> optionalCategory = categoryRepository.findById(categoryId);
        if (optionalCategory.isEmpty()) {
            throw new IllegalArgumentException("Category not found with ID: " + categoryId);
        }

        Transaction transaction = optionalTransaction.get();
        Category category = optionalCategory.get();

        transaction.setCategory(category);
        transaction = transactionRepository.save(transaction);

        // Add merchant to category if not already present
        if (transaction.getMerchant() != null &&
            !merchantCategoryRepository.existsByCategoryIdAndMerchant(categoryId, transaction.getMerchant())) {
            MerchantCategory merchantCategory = new MerchantCategory();
            merchantCategory.setCategory(category);
            merchantCategory.setMerchant(transaction.getMerchant());
            merchantCategory.setCreatedAt(LocalDateTime.now());
            merchantCategoryRepository.save(merchantCategory);
        }

        // Assign all other uncategorized matching transactions to this category
        assignMatchingUncategorizedTransactions(category);

        return transaction;
    }

    /**
     * Assign all uncategorized transactions that match the category by merchant criteria.
     */
    private void assignMatchingUncategorizedTransactions(Category category) {
        List<Transaction> uncategorizedTransactions = transactionRepository.findByNullCategory();
        for (Transaction transaction : uncategorizedTransactions) {
            if (matchesCategory(transaction, category)) {
                transaction.setCategory(category);
                transactionRepository.save(transaction);
            }
        }
    }

    /**
     * Auto-categorize a transaction based on merchant matching.
     */
    public void categorizeTransaction(Transaction transaction) {
        if (transaction.getMerchant() == null || transaction.getMerchant().trim().isEmpty()) {
            return;
        }

        List<Category> categories = categoryRepository.findAll();
        for (Category category : categories) {
            if (matchesCategory(transaction, category)) {
                transaction.setCategory(category);
                break;
            }
        }
    }

    /**
     * Check if a transaction matches a category based on merchant keywords.
     */
    private boolean matchesCategory(Transaction transaction, Category category) {
        List<String> merchants = merchantCategoryRepository.findMerchantNamesByCategory(category.getId());
        String transactionMerchant = transaction.getMerchant().toUpperCase();

        for (String merchant : merchants) {
            if (transactionMerchant.contains(merchant.toUpperCase())) {
                return true;
            }
        }
        return false;
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAllWithMerchants();
    }

    public List<CategoryDto> getAllCategoryDtos() {
        return getAllCategories().stream()
                .map(this::toDto)
                .collect(java.util.stream.Collectors.toList());
    }

    public CategoryDto toDto(Category category) {
        if (category == null) {
            return null;
        }

        List<String> merchantNames = category.getMerchants() == null
                ? java.util.Collections.emptyList()
                : category.getMerchants().stream()
                        .map(com.example.expenseapp.model.MerchantCategory::getMerchant)
                        .collect(java.util.stream.Collectors.toList());
        return DtoMapper.toCategoryDto(category, merchantNames);
    }
}
