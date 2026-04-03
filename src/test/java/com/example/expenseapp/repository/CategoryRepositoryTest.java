package com.example.expenseapp.repository;

import com.example.expenseapp.model.Category;
import com.example.expenseapp.model.MerchantCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ComponentScan(basePackages = "com.example.expenseapp.repository")
@ActiveProfiles("test")
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private MerchantCategoryRepository merchantCategoryRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private Category testCategory;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        merchantCategoryRepository.deleteAll();
        categoryRepository.deleteAll();

        testCategory = new Category();
        testCategory.setCategoryName("Groceries");
        testCategory.setCreatedAt(LocalDateTime.now());
        testCategory = categoryRepository.save(testCategory);
    }

    @Test
    void saveCategorySuccessfully() {
        Category category = new Category();
        category.setCategoryName("Electronics");
        category.setCreatedAt(LocalDateTime.now());

        Category savedCategory = categoryRepository.save(category);

        assertNotNull(savedCategory.getId());
        assertEquals("Electronics", savedCategory.getCategoryName());
    }

    @Test
    void findCategoryByName() {
        Optional<Category> found = categoryRepository.findByCategoryName("Groceries");

        assertTrue(found.isPresent());
        assertEquals("Groceries", found.get().getCategoryName());
    }

    @Test
    void findCategoryById() {
        Optional<Category> found = categoryRepository.findById(testCategory.getId());

        assertTrue(found.isPresent());
        assertEquals("Groceries", found.get().getCategoryName());
    }

    @Test
    void saveMerchantCategory() {
        MerchantCategory mc = new MerchantCategory();
        mc.setMerchant("AMAZON");
        mc.setCategory(testCategory);
        mc.setCreatedAt(LocalDateTime.now());

        MerchantCategory saved = merchantCategoryRepository.save(mc);

        assertNotNull(saved.getId());
        assertEquals("AMAZON", saved.getMerchant());
        assertEquals(testCategory.getId(), saved.getCategory().getId());
    }

    @Test
    void findMerchantsByCategory() {
        MerchantCategory mc1 = new MerchantCategory();
        mc1.setMerchant("AMAZON");
        mc1.setCategory(testCategory);
        mc1.setCreatedAt(LocalDateTime.now());

        MerchantCategory mc2 = new MerchantCategory();
        mc2.setMerchant("FLIPKART");
        mc2.setCategory(testCategory);
        mc2.setCreatedAt(LocalDateTime.now());

        merchantCategoryRepository.save(mc1);
        merchantCategoryRepository.save(mc2);

        List<MerchantCategory> merchants = merchantCategoryRepository.findByCategory(testCategory);

        assertNotNull(merchants);
        assertEquals(2, merchants.size());
    }

    @Test
    void checkMerchantExistsInCategory() {
        MerchantCategory mc = new MerchantCategory();
        mc.setMerchant("AMAZON");
        mc.setCategory(testCategory);
        mc.setCreatedAt(LocalDateTime.now());
        merchantCategoryRepository.save(mc);

        boolean exists = merchantCategoryRepository.existsByCategoryIdAndMerchant(testCategory.getId(), "AMAZON");

        assertTrue(exists);
    }

    @Test
    void checkMerchantDoesNotExist() {
        boolean exists = merchantCategoryRepository.existsByCategoryIdAndMerchant(testCategory.getId(), "COSTCO");

        assertFalse(exists);
    }

    @Test
    void findMerchantNamesByCategory() {
        MerchantCategory mc1 = new MerchantCategory();
        mc1.setMerchant("AMAZON");
        mc1.setCategory(testCategory);
        mc1.setCreatedAt(LocalDateTime.now());

        MerchantCategory mc2 = new MerchantCategory();
        mc2.setMerchant("FLIPKART");
        mc2.setCategory(testCategory);
        mc2.setCreatedAt(LocalDateTime.now());

        merchantCategoryRepository.save(mc1);
        merchantCategoryRepository.save(mc2);

        List<String> merchants = merchantCategoryRepository.findMerchantNamesByCategory(testCategory.getId());

        assertNotNull(merchants);
        assertEquals(2, merchants.size());
        assertTrue(merchants.contains("AMAZON"));
        assertTrue(merchants.contains("FLIPKART"));
    }

    @Test
    void deleteByCategory() {
        MerchantCategory mc = new MerchantCategory();
        mc.setMerchant("AMAZON");
        mc.setCategory(testCategory);
        mc.setCreatedAt(LocalDateTime.now());
        merchantCategoryRepository.save(mc);

        merchantCategoryRepository.deleteByCategory(testCategory);

        List<MerchantCategory> remaining = merchantCategoryRepository.findByCategory(testCategory);
        assertTrue(remaining.isEmpty());
    }

    @Test
    void compositUniqueConstraintEnforced() {
        MerchantCategory mc1 = new MerchantCategory();
        mc1.setMerchant("AMAZON");
        mc1.setCategory(testCategory);
        mc1.setCreatedAt(LocalDateTime.now());
        merchantCategoryRepository.save(mc1);

        MerchantCategory mc2 = new MerchantCategory();
        mc2.setMerchant("AMAZON");
        mc2.setCategory(testCategory);
        mc2.setCreatedAt(LocalDateTime.now());

        // This should fail due to unique constraint
        assertThrows(Exception.class, () -> {
            merchantCategoryRepository.save(mc2);
            merchantCategoryRepository.flush();
        });
    }

    @Test
    void findCategoriesByMerchantKeyword() {
        MerchantCategory mc = new MerchantCategory();
        mc.setMerchant("AMAZON");
        mc.setCategory(testCategory);
        mc.setCreatedAt(LocalDateTime.now());
        merchantCategoryRepository.save(mc);

        List<Category> found = categoryRepository.findCategoriesByMerchantKeyword("AMAZ");

        assertNotNull(found);
        assertEquals(1, found.size());
        assertEquals("Groceries", found.get(0).getCategoryName());
    }
}
