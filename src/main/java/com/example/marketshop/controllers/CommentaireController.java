package com.example.marketshop.controllers;

import com.example.marketshop.models.Commentaire;
import com.example.marketshop.services.CommentaireService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/commentaire")
public class CommentaireController {

    @Autowired
    private CommentaireService commentaireService;

    // Ajouter un commentaire pour un client et un produit
    @PostMapping("/add/{idClient}/{idProduct}")
    public ResponseEntity<Commentaire> addCommentaire(
            @PathVariable Long idClient,
            @PathVariable Long idProduct,
            @RequestBody Commentaire commentaire) {

        Commentaire saved = commentaireService.addCommentaire(idClient, idProduct, commentaire);
        return ResponseEntity.ok(saved);
    }

    // Récupérer les commentaires d'un client
    @GetMapping("/byclient/{idClient}")
    public ResponseEntity<List<Commentaire>> getCommentairesByClient(@PathVariable Long idClient) {
        return ResponseEntity.ok(commentaireService.getCommentairesByClient(idClient));
    }

    // Récupérer les commentaires d'un produit
    @GetMapping("/byproduct/{idProduct}")
    public ResponseEntity<List<Commentaire>> getCommentairesByProduct(@PathVariable Long idProduct) {
        return ResponseEntity.ok(commentaireService.getCommentairesByProduct(idProduct));
    }
}
