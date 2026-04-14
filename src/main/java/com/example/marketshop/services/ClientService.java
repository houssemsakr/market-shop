package com.example.marketshop.services;

import com.example.marketshop.models.*;
import com.example.marketshop.repositories.ClientRepository;
import com.example.marketshop.repositories.UserRepository;
import com.example.marketshop.repositories._OrderRepository;
import com.example.marketshop.request.ClientRegisterRequest;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@AllArgsConstructor
@Service
public class ClientService {
    private  final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    @Autowired
    StorageService storageService;
    @Autowired
    private ClientRepository clientRepository;
   @Autowired
    private _OrderRepository orderRepository;

    public Client register(ClientRegisterRequest request, MultipartFile imageFile) {
        String encodedPassword = passwordEncoder.encode(request.getPassword());
        // Créer un nouvel utilisateur vendeur
        Client client = Client.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .userName(request.getUserName())
                .password(encodedPassword)// Note: Vous devriez encoder le mot de passe
                .birthDate(request.getBirthDate())
                .isEnabled(true)
                .role(_Role.ROLE_CLIENT)
                .build();

        // Gérer l'upload de l'image si elle existe
        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = saveImage(imageFile);
            client.setImage(fileName);
        }

        // Sauvegarder dans la base de données
        return clientRepository.save(client);
    }

    private String saveImage(MultipartFile imageFile) {
        // Logique pour sauvegarder l'image

        return imageFile.getOriginalFilename();
    }







    public List<Client> getAllClients() {
        return clientRepository.findAll();
    }


    public Client getClientById(Long id) {
        return clientRepository.findById(id)
         .orElseThrow(() -> new RuntimeException("Produit non trouvé avec l'ID : " + id));
    }



    public Client updateClient(Long id, Client client, MultipartFile imageFile) {
        Client existingClient = clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client non trouvé avec l'ID : " + id));

        // Mettre à jour les champs
        existingClient.setFullName(client.getFullName());
        existingClient.setEmail(client.getEmail());
        existingClient.setBirthDate(client.getBirthDate());
        existingClient.setUserName(client.getUsername());

        // Gérer l'image seulement si un fichier est fourni
        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = storageService.store(imageFile);
            existingClient.setImage(fileName);
        }

        return clientRepository.save(existingClient);
    }

    public void deleteClient(Long id) {

        clientRepository.deleteById(id);
    }


}