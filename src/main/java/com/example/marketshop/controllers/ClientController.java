package com.example.marketshop.controllers;

import com.example.marketshop.models.Client;
import com.example.marketshop.request.ClientRegisterRequest;
import com.example.marketshop.services.ClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder;

import java.util.List;
@RestController
@RequestMapping("/client")
public class ClientController {
    @Autowired
    private ClientService clientService ;

    // CREATE



    @PostMapping(value = "/auth/register", consumes = {"multipart/form-data"})
    public ResponseEntity<?> registerWithFormData(
            @RequestParam("fullName") String fullName,
            @RequestParam("email") String email,
            @RequestParam("userName") String userName,
            @RequestParam("password") String password,
            @RequestParam("birthDate") String birthDate,
            @RequestParam(value = "image", required = false) MultipartFile imageFile) {
        try {
            ClientRegisterRequest request = new ClientRegisterRequest();
            request.setFullName(fullName);
            request.setEmail(email);
            request.setUserName(userName);
            request.setPassword(password);
            request.setBirthDate(java.time.LocalDate.parse(birthDate));


            Client client = clientService.register(request, imageFile);
            return ResponseEntity.ok("Clieent registered successfully!");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
    // READ ALL
    @GetMapping("/clienttList")
    public List<Client> getAllClients() {
        List<Client> clients = clientService.getAllClients();

        clients.forEach(c -> {
            if (c.getImage() != null) {
                String imageUrl = MvcUriComponentsBuilder
                        .fromMethodName(UploadController.class, "getFile", c.getImage())
                        .build().toString();
                c.setImage(imageUrl);
            }
        });

        return clients;
    }

    // READ BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Client> getClientById(@PathVariable Long id) {
        try {
            Client client = clientService.getClientById(id);

            // Ajouter l’URL générée
            String imageUrl = MvcUriComponentsBuilder
                    .fromMethodName(UploadController.class, "getFile", client.getImage())
                    .build().toString();

            client.setImage(imageUrl);

            return new ResponseEntity<>(client, HttpStatus.OK);

        } catch (RuntimeException e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }


    // UPDATE
    @PutMapping("/update/{id}")
    public Client updateClient(@PathVariable Long id, @ModelAttribute Client client,@RequestPart MultipartFile imageFile) {
        return clientService.updateClient(id, client,imageFile);
    }

    // DELETE
    @DeleteMapping("/delete/{id}")
    void deleteClient(@PathVariable Long id) {
        clientService.deleteClient(id);
    }

}

