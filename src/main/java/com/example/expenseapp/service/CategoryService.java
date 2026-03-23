package com.example.expenseapp.service;

import com.example.expenseapp.model.Category;
import com.example.expenseapp.model.MerchantCategory;
import com.example.expenseapp.model.Transaction;
import com.example.expenseapp.repository.CategoryRepository;
import com.example.expenseapp.repository.MerchantCategoryRepository;
import com.example.expenseapp.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
            if (merchant != null && !merchant.trim().isEmpty()) {
                MerchantCategory mc = new MerchantCategory();
                mc.setMerchant(merchant.trim());
                mc.setCategory(category);
                mc.setCreatedAt(LocalDateTime.now());
                merchantCategoryRepository.save(mc);
            }
        }

        // Auto-categorize matching transactions
        categorizeMatchingTransactions(category);

        return category;
    }

    /**
     * Update an existing category and rescan/recategorize transactions.
     */
    @Transactional
    public Category updateCategory(Long categoryId, String categoryName, List<String> merchants) {
        Category category = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new IllegalArgumentException("Category not found with ID: " + categoryId));

        // Check if new category name conflicts with existing category
        if (!category.getCategoryName().equals(categoryName)) {
            if (categoryRepository.findByCategoryName(categoryName).isPresent()) {
                throw new IllegalArgumentException("Category '" + categoryName + "' already exists.");
            }
            category.setCategoryName(categoryName);
        }

        // Remove old merchants
        merchantCategoryRepository.deleteByCategory(category);

        // Add new merchants
        for (String merchant : merchants) {
            if (merchant != null && !merchant.trim().isEmpty()) {
                MerchantCategory mc = new MerchantCategory();
                mc.setMerchant(merchant.trim());
                mc.setCategory(category);
                mc.setCreatedAt(LocalDateTime.now());
                merchantCategoryRepository.save(mc);
            }
        }

        // Reset category on all transactions that were assigned to this category
        List<Transaction> transactionsInCategory = transactionRepository.findByCategoryId(categoryId);
        for (Transaction t : transactionsInCategory) {
            t.setCategory(null);
            transactionRepository.save(t);
        }

        // Re-categorize transactions with new merchant list
        categorizeMatchingTransactions(category);

        return categoryRepository.save(category);
    }

    /**
     * Delete a category. Sets category to NULL for all associated transactions.
     */
    @Transactional
    public void deleteCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new IllegalArgumentException("Category not found with ID: " + categoryId));

        // Set category to null for all transactions
        List<Transaction> transactions = transactionRepository.findByCategoryId(categoryId);
        for (Transaction t : transactions) {
            t.setCategory(null);
            transactionRepository.save(t);
        }

        // Delete the category (merchants cascade delete)
        categoryRepository.delete(category);
    }

    /**
     * Get all categories with their merchants.
     */
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public java.util.List<com.example.expenseapp.dto.CategoryDto> getAllCategoryDtos() {
        return getAllCategories().stream()
                .map(this::toDto)
                .collect(java.util.stream.Collectors.toList());
    }

    public com.example.expenseapp.dto.CategoryDto toDto(Category category) {
        if (category == null) {
            return null;
        }

        java.util.List<String> merchantNames = merchantCategoryRepository.findMerchantNamesByCategory(category.getId());
        return com.example.expenseapp.util.DtoMapper.toCategoryDto(category, merchantNames);
    }

    /**
     * Assign a category to a transaction and add merchant to category if new.
     */
    @Transactional
    public Transaction assignCategoryToTransaction(Long transactionId, Long categoryId) {
        Transaction transaction = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new IllegalArgumentException("Transaction not found with ID: " + transactionId));

        Category category = categoryRepository.findById(categoryId)
            .orElseThrow(() -> new IllegalArgumentException("Category not found with ID: " + categoryId));

        // Set category on transaction
        transaction.setCategory(category);
        transaction = transactionRepository.save(transaction);

        // Add merchant to category if not already present
        if (transaction.getMerchant() != null && !transaction.getMerchant().isEmpty()) {
            boolean merchantExists = merchantCategoryRepository.existsByCategoryIdAndMerchant(
                categoryId, transaction.getMerchant());
            
            if (!merchantExists) {
                MerchantCategory mc = new MerchantCategory();
                mc.setMerchant(transaction.getMerchant());
                mc.setCategory(category);
                mc.setCreatedAt(LocalDateTime.now());
                merchantCategoryRepository.save(mc);
            }
        }

        return transaction;
    }

    /**
     * Auto-categorize transactions by matching merchant names.
     * Uses partial matching: transaction.merchant contains any of category's merchants.
     */
    private void categorizeMatchingTransactions(Category category) {
        List<String> categoryMerchants = merchantCategoryRepository.findMerchantNamesByCategory(category.getId());
        
        if (categoryMerchants.isEmpty()) {
            return; // No merchants to match against
        }

        // Find all uncategorized transactions
        List<Transaction> uncategorizedTransactions = transactionRepository.findByNullCategory();

        for (Transaction transaction : uncategorizedTransactions) {
            if (transaction.getMerchant() != null && !transaction.getMerchant().isEmpty()) {
                // Check if transaction merchant contains any category merchant (partial match)
                for (String categoryMerchant : categoryMerchants) {
                    if (transaction.getMerchant().contains(categoryMerchant)) {
                        transaction.setCategory(category);
                        transactionRepository.save(transaction);
                        break; // Only assign to first matching category
                    }
                }
            }
        }
    }

    /**
     * Categorize a single transaction by matching against all categories.
     * Called during transaction upload.
     */
    @Transactional
    public void categorizeTransaction(Transaction transaction) {
        if (transaction.getMerchant() == null || transaction.getMerchant().isEmpty() || transaction.getCategory() != null) {
            return; // Skip if no merchant or already categorized
        }

        // Get all categories
        List<Category> categories = categoryRepository.findAll();

        // Try to find a matching category for this transaction
        for (Category category : categories) {
            List<String> merchants = merchantCategoryRepository.findMerchantNamesByCategory(category.getId());
            for (String merchant : merchants) {
                if (transaction.getMerchant().contains(merchant)) {
                    transaction.setCategory(category);
                    return; // Assign to first matching category
                }
            }
        }
    }
}
