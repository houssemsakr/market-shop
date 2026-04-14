package com.example.marketshop.services;

import com.example.marketshop.models.Vendeur;
import com.example.marketshop.models._Role;
import com.example.marketshop.repositories.UserRepository;
import com.example.marketshop.repositories.VendeurRepository;
import com.example.marketshop.request.VendeurRegisterRequest;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@AllArgsConstructor

public class VendeurService {
    private  final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    @Autowired
    private VendeurRepository vendeurRepository;
    @Autowired
    StorageService storageService;

    public Vendeur register(VendeurRegisterRequest request, MultipartFile imageFile) {
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        Vendeur vendeur = Vendeur.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .userName(request.getUserName())
                .password(encodedPassword)
                .birthDate(request.getBirthDate())
                .campanyName(request.getCampanyName())
                .isEnabled(true)
                .role(_Role.ROLE_VENDEUR)
                .build();


        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = saveImage(imageFile);
            vendeur.setImage(fileName);
        }


        return vendeurRepository.save(vendeur);
    }

    private String saveImage(MultipartFile imageFile) {

        return imageFile.getOriginalFilename();
    }



    // UPDATE - Mettre à jour un vendeur
    public Vendeur updateVendeur(Long id, Vendeur vendeurDetails, MultipartFile imageFile) {
        Vendeur existingVendeur = vendeurRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Vendeur non trouvé avec l'ID : " + id));

        // Mettre à jour les champs
        existingVendeur.setFullName(vendeurDetails.getFullName());
        existingVendeur.setEmail(vendeurDetails.getEmail());
        existingVendeur.setBirthDate(vendeurDetails.getBirthDate());
        existingVendeur.setUserName(vendeurDetails.getUsername());
        existingVendeur.setCampanyName(vendeurDetails.getCampanyName());


        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                String fileName = storageService.store(imageFile);
                existingVendeur.setImage(fileName);
            } catch (RuntimeException e) {

                System.err.println("Erreur lors du stockage de l'image: " + e.getMessage());

            }
        }

        return vendeurRepository.save(existingVendeur);
    }


    public List<Vendeur> getAllVendeurs() {
        return vendeurRepository.findAll();
    }


    public Vendeur getVendeurById(Long id) {
        return vendeurRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Produit non trouvé avec l'ID : " + id));
    }


    public void deleteVendeur(Long id) {
        vendeurRepository.deleteById(id);
    }

}