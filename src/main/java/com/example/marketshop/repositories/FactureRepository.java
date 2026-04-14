package com.example.marketshop.repositories;

import com.example.marketshop.models.Facture;
import com.example.marketshop.models.StatutFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FactureRepository extends JpaRepository<Facture, Long> {

    Optional<Facture> findByNumeroFacture(String numeroFacture);

    List<Facture> findByClientId(Long clientId);

    List<Facture> findByCommandeId(Long commandeId);

    List<Facture> findByStatut(StatutFacture statut);

    List<Facture> findByPaiementId(Long paiementId);

    List<Facture> findByDateFacturationBetween(LocalDateTime start, LocalDateTime end);

    List<Facture> findByDateEcheanceBeforeAndStatutNot(LocalDateTime date, StatutFacture statut);

    @Query("SELECT f FROM Facture f WHERE f.client.id = :clientId AND YEAR(f.dateFacturation) = :year")
    List<Facture> findByClientAndYear(Long clientId, int year);

    @Query("SELECT SUM(f.montantTTC) FROM Facture f WHERE f.statut = 'PAYEE' AND f.dateFacturation BETWEEN :start AND :end")
    Double getChiffreAffairesPeriode(LocalDateTime start, LocalDateTime end);
}