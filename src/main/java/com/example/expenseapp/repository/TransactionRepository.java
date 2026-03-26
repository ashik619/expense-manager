package com.example.expenseapp.repository;

import com.example.expenseapp.model.Transaction;
import com.example.expenseapp.dto.CategorySummaryDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.Tuple;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Checks if a transaction with the given unique identifier already exists.
    @Query("SELECT CASE WHEN COUNT(t) > 0 THEN TRUE ELSE FALSE END FROM Transaction t WHERE t.transactionDate = :transactionDate AND t.particulars = :particulars AND t.debit = :debit AND t.credit = :credit")
    boolean existsByIdentifier(@Param("transactionDate") LocalDate transactionDate,
                               @Param("particulars") String particulars,
                               @Param("debit") BigDecimal debit,
                               @Param("credit") BigDecimal credit);

    // Retrieves transactions for a specific month and year.
    @Query("SELECT t FROM Transaction t LEFT JOIN FETCH t.category c LEFT JOIN FETCH c.merchants WHERE YEAR(t.transactionDate) = :year AND MONTH(t.transactionDate) = :month ORDER BY t.transactionDate ASC")
    List<Transaction> findByYearAndMonth(@Param("year") int year, @Param("month") int month);

    // Deletes transactions for a specific month and year.
    @Modifying
    @Query("DELETE FROM Transaction t WHERE YEAR(t.transactionDate) = :year AND MONTH(t.transactionDate) = :month")
    void deleteByYearAndMonth(@Param("year") int year, @Param("month") int month);

    // Find transactions with null category
    @Query("SELECT t FROM Transaction t WHERE t.category IS NULL")
    List<Transaction> findByNullCategory();

    // Find transactions by category id
    @Query("SELECT t FROM Transaction t WHERE t.category.id = :categoryId")
    List<Transaction> findByCategoryId(@Param("categoryId") Long categoryId);

    // Get category-wise summary aggregating debit, credit, and transaction count
    @Query("SELECT NEW com.example.expenseapp.dto.CategorySummaryDto(" +
            "COALESCE(c.categoryName, 'Uncategorized'), " +
            "COALESCE(SUM(t.debit), 0), " +
            "COALESCE(SUM(t.credit), 0), " +
            "COUNT(t)) " +
            "FROM Transaction t LEFT JOIN t.category c " +
            "WHERE YEAR(t.transactionDate) = :year AND MONTH(t.transactionDate) = :month " +
            "GROUP BY c.id, c.categoryName " +
            "ORDER BY COALESCE(SUM(t.debit), 0) + COALESCE(SUM(t.credit), 0) DESC")
    List<CategorySummaryDto> getCategoryWiseSummary(@Param("year") int year, @Param("month") int month);

    // Get optimized monthly summary with just totals (debit and credit)
    @Query("SELECT COALESCE(SUM(t.debit), 0) as totalDebit, COALESCE(SUM(t.credit), 0) as totalCredit " +
            "FROM Transaction t " +
            "WHERE YEAR(t.transactionDate) = :year AND MONTH(t.transactionDate) = :month")
    Optional<Tuple> getMonthlySummaryOptimized(@Param("year") int year, @Param("month") int month);

    // deleteAll() is inherited from JpaRepository
}
