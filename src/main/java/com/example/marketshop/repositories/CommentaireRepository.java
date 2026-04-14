package com.example.marketshop.repositories;

import com.example.marketshop.models.Commentaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {

    // Récupérer les commentaires d'un client
    List<Commentaire> findByClientId(Long clientId);

    // Récupérer les commentaires d'un produit
    List<Commentaire> findByProductId(Long productId);
}
