package com.example.marketshop.services;

import com.example.marketshop.models.Client;
import com.example.marketshop.models.Commentaire;
import com.example.marketshop.models.Products;
import com.example.marketshop.repositories.ClientRepository;
import com.example.marketshop.repositories.CommentaireRepository;
import com.example.marketshop.repositories.ProductsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CommentaireService {

    @Autowired
    private CommentaireRepository commentaireRepository;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private ProductsRepository productsRepository;
    @Autowired
    private NotificationService notificationService;

    // Ajouter un commentaire par client et produit
    public Commentaire addCommentaire(Long idClient, Long idProduct, Commentaire commentaire) {
        Client client = clientRepository.findById(idClient)
                .orElseThrow(() -> new RuntimeException("Client non trouvé"));

        Products product = productsRepository.findById(idProduct)
                .orElseThrow(() -> new RuntimeException("Produit non trouvé"));

        commentaire.setClient(client);
        commentaire.setProduct(product);

        // Après création du commentaire

        return commentaireRepository.save(commentaire);
    }

    // Récupérer tous les commentaires d'un client
    public List<Commentaire> getCommentairesByClient(Long idClient) {
        return commentaireRepository.findByClientId(idClient);
    }

    // Récupérer tous les commentaires d'un produit
    public List<Commentaire> getCommentairesByProduct(Long idProduct) {
        return commentaireRepository.findByProductId(idProduct);
    }
}
