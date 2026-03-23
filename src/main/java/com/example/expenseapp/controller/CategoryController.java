package com.example.expenseapp.controller;

import com.example.expenseapp.model.Category;
import com.example.expenseapp.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
@CrossOrigin(origins = "http://localhost:5173")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    /**
     * Create a new category with merchants
     * Request body: { "categoryName": "Groceries", "merchants": ["AMAZON", "FLIPKART"] }
     */
    @PostMapping
    @CrossOrigin(origins = "*")
    public ResponseEntity<?> createCategory(@RequestBody Map<String, Object> request) {
        try {
            String categoryName = (String) request.get("categoryName");
            @SuppressWarnings("unchecked")
            List<String> merchants = (List<String>) request.get("merchants");

            if (categoryName == null || categoryName.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Category name is required.");
            }

            Category category = categoryService.createCategory(categoryName, merchants != null ? merchants : List.of());
            com.example.expenseapp.dto.CategoryDto dto = categoryService.toDto(category);
            return ResponseEntity.status(HttpStatus.CREATED).body(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error creating category: " + e.getMessage());
        }
    }

    /**
     * Get all categories with their merchants
     */
    @GetMapping
    public ResponseEntity<?> getAllCategories() {
        try {
            java.util.List<com.example.expenseapp.dto.CategoryDto> categoryDtos = categoryService.getAllCategoryDtos();
            return ResponseEntity.ok(categoryDtos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error retrieving categories: " + e.getMessage());
        }
    }

    /**
     * Update an existing category
     * Request body: { "categoryName": "Groceries", "merchants": ["AMAZON", "FLIPKART", "COSTCO"] }
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateCategory(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        try {
            String categoryName = (String) request.get("categoryName");
            @SuppressWarnings("unchecked")
            List<String> merchants = (List<String>) request.get("merchants");

            if (categoryName == null || categoryName.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Category name is required.");
            }

            Category category = categoryService.updateCategory(id, categoryName, merchants != null ? merchants : List.of());
            com.example.expenseapp.dto.CategoryDto dto = categoryService.toDto(category);
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error updating category: " + e.getMessage());
        }
    }

    /**
     * Delete a category
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteCategory(@PathVariable Long id) {
        try {
            categoryService.deleteCategory(id);
            return ResponseEntity.ok("Category deleted successfully.");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error deleting category: " + e.getMessage());
        }
    }
}
