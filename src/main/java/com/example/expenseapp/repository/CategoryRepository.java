package com.example.expenseapp.repository;

import com.example.expenseapp.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Find category by name
    Optional<Category> findByCategoryName(String categoryName);

    // Find categories that have merchants matching a keyword (for auto-categorization)
    @Query("SELECT DISTINCT c FROM Category c JOIN c.merchants m WHERE LOWER(m.merchant) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Category> findCategoriesByMerchantKeyword(@Param("keyword") String keyword);

    // Find category by merchant (exact match)
    @Query("SELECT c FROM Category c JOIN c.merchants m WHERE m.merchant = :merchant")
    Optional<Category> findByMerchant(@Param("merchant") String merchant);

    // Find all categories with merchants eagerly loaded
    @Query("SELECT DISTINCT c FROM Category c LEFT JOIN FETCH c.merchants")
    List<Category> findAllWithMerchants();
}
