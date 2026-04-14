package com.example.marketshop.controllers;

import com.example.marketshop.models.Category;
import com.example.marketshop.services.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/categories")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    // POST pour créer une catégorie sans image
    @PostMapping("/add")
    Category createCategory(@RequestBody Category category) {
        return categoryService.createCategory(category);
    }

    // POST pour créer une catégorie avec image
    @PostMapping(value = "/add-with-image", consumes = {"multipart/form-data"})
    Category createCategoryWithImage(
            @RequestPart("category") Category category,
            @RequestPart(value = "image", required = false) MultipartFile imageFile) {
        return categoryService.createCategoryWithImage(category, imageFile);
    }

    @GetMapping("/categoryList")
    List<Category> getAllCategories() {
        return categoryService.getAllCategories();
    }

    @GetMapping("/{id}")
    Category getCategoryById(@PathVariable Long id) {
        return categoryService.getCategoryById(id);
    }

    // PUT pour mettre à jour une catégorie sans image
    @PutMapping("/update/{id}")
    Category updateCategory(@PathVariable Long id, @RequestBody Category categoryDetails) {
        return categoryService.updateCategory(id, categoryDetails);
    }

    // PUT pour mettre à jour une catégorie avec image
    @PutMapping(value = "/update-with-image/{id}", consumes = {"multipart/form-data"})
    Category updateCategoryWithImage(
            @PathVariable Long id,
            @RequestPart("category") Category categoryDetails,
            @RequestPart(value = "image", required = false) MultipartFile imageFile) {
        return categoryService.updateCategoryWithImage(id, categoryDetails, imageFile);
    }

    @DeleteMapping("/delete/{id}")
    void deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
    }
}