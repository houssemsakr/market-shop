package com.example.marketshop.services;

import com.example.marketshop.models.Category;
import com.example.marketshop.models.Products;
import com.example.marketshop.models.Vendeur;
import com.example.marketshop.repositories.CategoryRepository;
import com.example.marketshop.repositories.ProductsRepository;
import com.example.marketshop.repositories.VendeurRepository;
import com.example.marketshop.request.ProductDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {
    @Autowired
    StorageService storageService;
    @Autowired
    private ProductsRepository productsRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private VendeurRepository vendeurRepository;
    public Products addProduct(Products products){
        return productsRepository.save(products);
    }
    public Products updateProduct(Long id, Products productDetails) {

        // 1 Vérifier si le produit existe
        Products existingProduct = getProductById(id);

        // 2 Mise à jour des champs simples
        existingProduct.setName(productDetails.getName());
        existingProduct.setDescription(productDetails.getDescription());
        existingProduct.setPrice(productDetails.getPrice());
        existingProduct.setInStock(productDetails.getInStock());
        existingProduct.setImage(productDetails.getImage());

        // 3 Mise à jour catégorie (OBLIGATOIRE)
        if (productDetails.getCategory() != null) {
            existingProduct.setCategory(productDetails.getCategory());
        }

        // 4 NE PAS ÉCRASER LE VENDEUR
        if (productDetails.getVendeur() != null) {
            existingProduct.setVendeur(productDetails.getVendeur());
        }

        // 5 Sauvegarde finale
        return productsRepository.save(existingProduct);
    }

    public List<Products> getAllProducts(){
        return productsRepository.findAll();
    }
    public Products getProductById(Long id) {
        return productsRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produit non trouvé avec l'ID : " + id));
    }
    public void deleteProduct(Long id){
        productsRepository.deleteById(id);
    }

    public Products saveProductByCategory(Long idcategory, Long idVendeur, Products products, MultipartFile imageFile) {

        Category category = categoryRepository.findById(idcategory)
                .orElseThrow(() -> new RuntimeException("Catégorie non trouvée avec l'ID : " + idcategory));

        Vendeur vendeur = vendeurRepository.findById(idVendeur)
                .orElseThrow(() -> new RuntimeException("Vendeur non trouvé avec l'ID : " + idVendeur));

        // Stocker l'image
        String fileName = storageService.store(imageFile);
        products.setImage(fileName);

        // Définir les relations
        products.setCategory(category);
        products.setVendeur(vendeur);

        // S'assurer que inStock n'est pas null
        if (products.getInStock() == null) {
            products.setInStock(true);
        }

        return productsRepository.save(products);
    }
    public List<Products> getProductsByVendeur(Long vendeurId) {
        return productsRepository.findByVendeurId(vendeurId);
    }

    public List<Products> getProductsByName(String name) {
        return productsRepository.findProductsByName(name);
    }

    private static final Logger logger = LoggerFactory.getLogger(ProductService.class);

    public List<ProductDTO> getProductsByCategory(Long categoryId) {
        List<Products> products = productsRepository.findByCategoryId(categoryId);

        // Convertir en DTO
        return products.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    private ProductDTO convertToDTO(Products product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setPrice(product.getPrice());
        dto.setInStock(product.getInStock());
        dto.setImage(product.getImage());

        // Convertir la catégorie
        if (product.getCategory() != null) {
            ProductDTO.CategoryDTO categoryDTO = new ProductDTO.CategoryDTO();
            categoryDTO.setId(product.getCategory().getId());
            categoryDTO.setName(product.getCategory().getName());
            categoryDTO.setDescription(product.getCategory().getDescription());
            categoryDTO.setImage(product.getCategory().getImage());
            dto.setCategory(categoryDTO);
        }

        // Convertir le vendeur
        if (product.getVendeur() != null) {
            ProductDTO.VendeurDTO vendeurDTO = new ProductDTO.VendeurDTO();
            vendeurDTO.setId(product.getVendeur().getId());
            vendeurDTO.setFullName(product.getVendeur().getFullName());
            vendeurDTO.setEmail(product.getVendeur().getEmail());
            dto.setVendeur(vendeurDTO);
        }

        return dto;
    }
}
