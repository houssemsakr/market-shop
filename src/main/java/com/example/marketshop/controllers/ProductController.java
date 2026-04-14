package com.example.marketshop.controllers;

import com.example.marketshop.models.Products;
import com.example.marketshop.request.ProductDTO;
import com.example.marketshop.services.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    // CREATE
    @PostMapping("/add")
    Products addProduct(@RequestBody Products products) {
        return productService.addProduct(products);
    }

    // READ ALL
    @GetMapping("/productList")
    List<Products> getAllProducts(){
        return productService.getAllProducts();
    }

    // READ BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Products> getProductById(@PathVariable Long id) {
        try {
            Products product = productService.getProductById(id);
            return new ResponseEntity<>(product, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }

    // UPDATE
    @PutMapping("update/{id}")
    Products updateProduct(@PathVariable Long id, @RequestBody Products productDetails) {
        return productService.updateProduct(id, productDetails);
    }

    // DELETE


    @PostMapping("/addproductbycategorie/{idcategory}/{idVendeur}")
    public Products addProductByCategory(
            @PathVariable Long idcategory,
            @PathVariable Long idVendeur,
            @ModelAttribute Products products,  // pas de fichier ici
            @RequestPart MultipartFile imageFile  // fichier séparé
    ) {
        return productService.saveProductByCategory(idcategory,idVendeur, products, imageFile);
    }


    @GetMapping("/by-vendeur/{vendeurId}")
    public List<Products> getProductsByVendeur(@PathVariable Long vendeurId) {
        return productService.getProductsByVendeur(vendeurId);
    }

    @GetMapping("/nameproducts/{name}")
    public List<Products> getProductsByName(@PathVariable String name) {
        return productService.getProductsByName(name);
    }
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/by-category/{categoryId}")
    public List<ProductDTO> getProductsByCategory(@PathVariable Long categoryId) {
        return productService.getProductsByCategory(categoryId);
    }



}