package com.example.marketshop.controllers;

import com.example.marketshop.models.Vendeur;
import com.example.marketshop.request.VendeurRegisterRequest;
import com.example.marketshop.services.VendeurService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/vendeur")
public class VendeurController {
    @Autowired
    private VendeurService vendeurService ;


    @PostMapping(value = "/auth/register/form", consumes = {"multipart/form-data"})
    public ResponseEntity<?> registerWithFormData(
            @RequestParam("fullName") String fullName,
            @RequestParam("email") String email,
            @RequestParam("userName") String userName,
            @RequestParam("password") String password,
            @RequestParam("birthDate") String birthDate,
            @RequestParam("campanyName") String campanyName,
            @RequestParam(value = "image", required = false) MultipartFile imageFile) {
        try {
            VendeurRegisterRequest request = new VendeurRegisterRequest();
            request.setFullName(fullName);
            request.setEmail(email);
            request.setUserName(userName);
            request.setPassword(password);
            request.setBirthDate(java.time.LocalDate.parse(birthDate));
            request.setCampanyName(campanyName);

            Vendeur vendeur = vendeurService.register(request, imageFile);
            return ResponseEntity.ok("Vendeur registered successfully!");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @GetMapping("/vendeurtList")
    public List<Vendeur> getAllVendeurs() {
        List<Vendeur> vendeurs = vendeurService.getAllVendeurs();

        vendeurs.forEach(v -> {
            if (v.getImage() != null) {
                String imageUrl = MvcUriComponentsBuilder
                        .fromMethodName(UploadController.class, "getFile", v.getImage())
                        .build().toString();
                v.setImage(imageUrl);
            }
        });

        return vendeurs;
    }

    // READ BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Vendeur> getVendeurById(@PathVariable Long id) {
        try {
            Vendeur vendeur = vendeurService.getVendeurById(id);

            if (vendeur.getImage() != null) {
                String imageUrl = MvcUriComponentsBuilder
                        .fromMethodName(UploadController.class, "getFile", vendeur.getImage())
                        .build().toString();

                vendeur.setImage(imageUrl);
            }

            return new ResponseEntity<>(vendeur, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }


    // UPDATE
    @PutMapping("/update/{id}")
    public Vendeur updateVendeur(
            @PathVariable Long id,
            @ModelAttribute Vendeur vendeur,
            @RequestPart MultipartFile imageFile
    ) {
        return vendeurService.updateVendeur(id, vendeur, imageFile);
    }


    // DELETE
    @DeleteMapping("/delete/{id}")
    void deleteVendeur(@PathVariable Long id) {
        vendeurService.deleteVendeur(id);
    }

}
