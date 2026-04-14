package com.example.marketshop.services;

import com.example.marketshop.models.Category;
import com.example.marketshop.repositories.CategoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryService.class);

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private StorageService storageService;

    // CREATE - Créer une nouvelle catégorie (version sans fichier)
    public Category createCategory(Category category) {
        // Validation basique
        if (category.getName() == null || category.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom de la catégorie ne peut pas être vide");
        }


        if (category.getImage() != null && category.getImage().trim().isEmpty()) {
            category.setImage(null);
        }

        return categoryRepository.save(category);
    }

    // CREATE - Créer une nouvelle catégorie avec image
    public Category createCategoryWithImage(Category category, MultipartFile imageFile) {
        // Validation basique
        if (category.getName() == null || category.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom de la catégorie ne peut pas être vide");
        }

        // Sauvegarder l'image si fournie
        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = storageService.store(imageFile);
            category.setImage(fileName);
            log.info("Image stockée pour nouvelle catégorie: {}", fileName);
        } else {
            category.setImage(null);
        }

        return categoryRepository.save(category);
    }

    // READ - Obtenir toutes les catégories
    public List<Category> getAllCategories() {
        List<Category> categories = categoryRepository.findAll();
        log.info("Récupération de {} catégories", categories.size());
        return categories;
    }

    // READ - Obtenir une catégorie par son ID
    public Category getCategoryById(Long id) {
        Optional<Category> category = categoryRepository.findById(id);
        if (category.isPresent()) {
            return category.get();
        } else {
            log.error("Catégorie non trouvée avec l'ID : {}", id);
            throw new RuntimeException("Catégorie non trouvée avec l'ID : " + id);
        }
    }

    // UPDATE - Mettre à jour une catégorie (version sans fichier)
    public Category updateCategory(Long id, Category categoryDetails) {
        // Vérifier si la catégorie existe
        Category existingCategory = getCategoryById(id);

        // Mettre à jour les champs
        existingCategory.setName(categoryDetails.getName());
        existingCategory.setDescription(categoryDetails.getDescription());

        // Gérer l'image
        if (categoryDetails.getImage() != null && !categoryDetails.getImage().trim().isEmpty()) {
            existingCategory.setImage(categoryDetails.getImage());
        } else {

        }

        log.info("Mise à jour de la catégorie ID: {}", id);
        return categoryRepository.save(existingCategory);
    }

    // UPDATE - Mettre à jour une catégorie avec image
    public Category updateCategoryWithImage(Long id, Category categoryDetails, MultipartFile imageFile) {
        // Vérifier si la catégorie existe
        Category existingCategory = getCategoryById(id);

        // Sauvegarder l'ancienne image pour suppression si nécessaire
        String oldImage = existingCategory.getImage();

        // Mettre à jour les champs
        existingCategory.setName(categoryDetails.getName());
        existingCategory.setDescription(categoryDetails.getDescription());

        // Mettre à jour l'image si un nouveau fichier est fourni
        if (imageFile != null && !imageFile.isEmpty()) {
            // Supprimer l'ancienne image si elle existe
            cleanupOldImage(oldImage);

            // Stocker la nouvelle image
            String fileName = storageService.store(imageFile);
            existingCategory.setImage(fileName);
            log.info("Nouvelle image stockée pour catégorie ID {}: {}", id, fileName);
        } else if (categoryDetails.getImage() != null && !categoryDetails.getImage().isEmpty()) {

            existingCategory.setImage(categoryDetails.getImage());
        }


        log.info("Mise à jour avec image de la catégorie ID: {}", id);
        return categoryRepository.save(existingCategory);
    }

    // DELETE - Supprimer une catégorie
    public void deleteCategory(Long id) {

        Category category = getCategoryById(id);


        cleanupOldImage(category.getImage());

        log.info("Suppression de la catégorie ID: {}", id);
        categoryRepository.delete(category);
    }

    // Méthode utilitaire pour nettoyer les anciennes images
    private void cleanupOldImage(String oldImageName) {
        if (oldImageName != null && !oldImageName.trim().isEmpty()) {
            try {
                boolean deleted = storageService.delete(oldImageName);
                if (deleted) {
                    log.info("Ancienne image supprimée: {}", oldImageName);
                }
            } catch (Exception e) {
                log.error("Erreur lors de la suppression de l'ancienne image: {}", oldImageName, e);

            }
        }
    }

    // Méthode pour mettre à jour seulement l'image
    public Category updateImageOnly(Long id, MultipartFile imageFile) {
        Category existingCategory = getCategoryById(id);

        if (imageFile != null && !imageFile.isEmpty()) {
            // Supprimer l'ancienne image
            cleanupOldImage(existingCategory.getImage());

            // Stocker la nouvelle image
            String fileName = storageService.store(imageFile);
            existingCategory.setImage(fileName);

            log.info("Image mise à jour pour catégorie ID {}: {}", id, fileName);
            return categoryRepository.save(existingCategory);
        } else {
            throw new IllegalArgumentException("Aucun fichier image fourni");
        }
    }

    // Vérifier si une catégorie existe par nom
    public boolean existsByName(String name) {
        return categoryRepository.findAll().stream()
                .anyMatch(category -> category.getName().equalsIgnoreCase(name));
    }
}