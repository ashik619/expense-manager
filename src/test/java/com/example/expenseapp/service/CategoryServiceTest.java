package com.example.expenseapp.service;

import com.example.expenseapp.model.Category;
import com.example.expenseapp.model.MerchantCategory;
import com.example.expenseapp.model.Transaction;
import com.example.expenseapp.repository.CategoryRepository;
import com.example.expenseapp.repository.MerchantCategoryRepository;
import com.example.expenseapp.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private MerchantCategoryRepository merchantCategoryRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private CategoryService categoryService;

    private Category testCategory;
    private Transaction testTransaction;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        testCategory = new Category();
        testCategory.setId(1L);
        testCategory.setCategoryName("Groceries");
        testCategory.setCreatedAt(LocalDateTime.now());
        
        testTransaction = new Transaction();
        testTransaction.setId(1L);
        testTransaction.setTransactionDate(LocalDate.of(2026, 3, 14));
        testTransaction.setValueDate(LocalDate.of(2026, 3, 14));
        testTransaction.setParticulars("COSTCO/PURCHASE/ONLINE/AMAZON/CREDIT");
        testTransaction.setMerchant("AMAZON");
        testTransaction.setDebit(BigDecimal.ZERO);
        testTransaction.setCredit(new BigDecimal("100.00"));
        testTransaction.setBalance(new BigDecimal("50000.00"));
        testTransaction.setImportBatchId(UUID.randomUUID().toString());
        testTransaction.setCreatedAt(LocalDateTime.now());
    }

    @Test
    void createCategory_success() {
        List<String> merchants = List.of("AMAZON", "FLIPKART");
        
        when(categoryRepository.findByCategoryName("Groceries")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenReturn(testCategory);
        when(merchantCategoryRepository.save(any(MerchantCategory.class))).thenReturn(new MerchantCategory());
        when(transactionRepository.findByNullCategory()).thenReturn(List.of(testTransaction));

        Category result = categoryService.createCategory("Groceries", merchants);

        assertNotNull(result);
        assertEquals("Groceries", result.getCategoryName());
        verify(categoryRepository).save(any(Category.class));
        verify(merchantCategoryRepository, times(2)).save(any(MerchantCategory.class));
    }

    @Test
    void createCategory_alreadyExists() {
        List<String> merchants = List.of("AMAZON");
        
        when(categoryRepository.findByCategoryName("Groceries")).thenReturn(Optional.of(testCategory));

        assertThrows(IllegalArgumentException.class, () -> {
            categoryService.createCategory("Groceries", merchants);
        }, "Category 'Groceries' already exists.");
    }

    @Test
    void updateCategory_success() {
        List<String> newMerchants = List.of("AMAZON", "FLIPKART", "COSTCO");
        
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
        when(categoryRepository.findByCategoryName("Groceries")).thenReturn(Optional.of(testCategory));
        when(merchantCategoryRepository.save(any(MerchantCategory.class))).thenReturn(new MerchantCategory());
        when(transactionRepository.findByCategoryId(1L)).thenReturn(List.of(testTransaction));
        when(merchantCategoryRepository.findMerchantNamesByCategory(1L)).thenReturn(newMerchants);
        when(transactionRepository.findByNullCategory()).thenReturn(List.of(testTransaction));
        when(categoryRepository.save(any(Category.class))).thenReturn(testCategory);

        Category result = categoryService.updateCategory(1L, "Groceries", newMerchants);

        assertNotNull(result);
        verify(merchantCategoryRepository).deleteByCategory(testCategory);
        verify(merchantCategoryRepository, times(3)).save(any(MerchantCategory.class));
    }

    @Test
    void updateCategory_categoryNotFound() {
        when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            categoryService.updateCategory(999L, "Groceries", List.of());
        }, "Category not found with ID: 999");
    }

    @Test
    void deleteCategory_success() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
        when(transactionRepository.findByCategoryId(1L)).thenReturn(List.of(testTransaction));

        categoryService.deleteCategory(1L);

        verify(transactionRepository).save(any(Transaction.class));
        verify(categoryRepository).delete(testCategory);
    }

    @Test
    void deleteCategory_categoryNotFound() {
        when(categoryRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            categoryService.deleteCategory(999L);
        }, "Category not found with ID: 999");
    }

    @Test
    void assignCategoryToTransaction_success() {
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(testTransaction));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
        when(merchantCategoryRepository.existsByCategoryIdAndMerchant(1L, "AMAZON")).thenReturn(false);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(testTransaction);
        when(merchantCategoryRepository.save(any(MerchantCategory.class))).thenReturn(new MerchantCategory());
        when(transactionRepository.findByNullCategory()).thenReturn(List.of());

        Transaction result = categoryService.assignCategoryToTransaction(1L, 1L);

        assertNotNull(result);
        assertEquals(testCategory, result.getCategory());
        verify(transactionRepository, times(1)).save(any(Transaction.class));
        verify(merchantCategoryRepository).save(any(MerchantCategory.class));
    }

    @Test
    void assignCategoryToTransaction_assignsMatchingUncategorizedTransactions() {
        Transaction uncategorized = new Transaction();
        uncategorized.setId(2L);
        uncategorized.setMerchant("AMAZON PAY");
        uncategorized.setCategory(null);

        when(transactionRepository.findById(1L)).thenReturn(Optional.of(testTransaction));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
        when(merchantCategoryRepository.existsByCategoryIdAndMerchant(1L, "AMAZON")).thenReturn(false);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(merchantCategoryRepository.save(any(MerchantCategory.class))).thenReturn(new MerchantCategory());
        when(transactionRepository.findByNullCategory()).thenReturn(List.of(uncategorized));
        when(merchantCategoryRepository.findMerchantNamesByCategory(1L)).thenReturn(List.of("AMAZON"));

        Transaction result = categoryService.assignCategoryToTransaction(1L, 1L);

        assertNotNull(result);
        assertEquals(testCategory, result.getCategory());
        assertEquals(testCategory, uncategorized.getCategory());
        verify(transactionRepository, times(2)).save(any(Transaction.class));
        verify(merchantCategoryRepository).save(any(MerchantCategory.class));
    }

    @Test
    void assignCategoryToTransaction_transactionNotFound() {
        when(transactionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> {
            categoryService.assignCategoryToTransaction(999L, 1L);
        }, "Transaction not found with ID: 999");
    }

    @Test
    void categorizeTransaction_partialMatch() {
        List<String> merchants = List.of("AMAZON");
        Category category = new Category();
        category.setId(1L);
        category.setCategoryName("Groceries");
        
        testTransaction.setMerchant("AMAZON PAY");
        testTransaction.setCategory(null);

        when(categoryRepository.findAll()).thenReturn(List.of(category));
        when(merchantCategoryRepository.findMerchantNamesByCategory(1L)).thenReturn(merchants);

        categoryService.categorizeTransaction(testTransaction);

        assertEquals(category, testTransaction.getCategory());
    }

    @Test
    void categorizeTransaction_noMatch() {
        List<String> merchants = List.of("FLIPKART");
        Category category = new Category();
        category.setId(1L);
        category.setCategoryName("Groceries");
        
        testTransaction.setMerchant("AMAZON PAY");
        testTransaction.setCategory(null);

        when(categoryRepository.findAll()).thenReturn(List.of(category));
        when(merchantCategoryRepository.findMerchantNamesByCategory(1L)).thenReturn(merchants);

        categoryService.categorizeTransaction(testTransaction);

        assertNull(testTransaction.getCategory());
    }

    @Test
    void categorizeTransaction_nullMerchant() {
        testTransaction.setMerchant(null);
        testTransaction.setCategory(null);

        categoryService.categorizeTransaction(testTransaction);

        assertNull(testTransaction.getCategory());
    }

    @Test
    void getAllCategories() {
        List<Category> categories = List.of(testCategory);

        when(categoryRepository.findAllWithMerchants()).thenReturn(categories);

        List<Category> result = categoryService.getAllCategories();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Groceries", result.get(0).getCategoryName());
    }
}
