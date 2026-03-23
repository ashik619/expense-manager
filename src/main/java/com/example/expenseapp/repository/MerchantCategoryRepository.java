package com.example.expenseapp.repository;

import com.example.expenseapp.model.MerchantCategory;
import com.example.expenseapp.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MerchantCategoryRepository extends JpaRepository<MerchantCategory, Long> {

    // Find all merchants for a category
    List<MerchantCategory> findByCategory(Category category);

    // Check if a merchant exists in a category
    @Query("SELECT CASE WHEN COUNT(m) > 0 THEN TRUE ELSE FALSE END FROM MerchantCategory m WHERE m.category.id = :categoryId AND m.merchant = :merchant")
    boolean existsByCategoryIdAndMerchant(@Param("categoryId") Long categoryId, @Param("merchant") String merchant);

    // Find merchant by category and merchant name
    Optional<MerchantCategory> findByCategoryAndMerchant(Category category, String merchant);

    // Delete all merchants for a category
    void deleteByCategory(Category category);

    // Find all merchants for a category as a list of strings
    @Query("SELECT m.merchant FROM MerchantCategory m WHERE m.category.id = :categoryId")
    List<String> findMerchantNamesByCategory(@Param("categoryId") Long categoryId);
}
