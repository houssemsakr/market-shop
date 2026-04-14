package com.example.marketshop.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "factures")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Facture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private String numeroFacture;
    private LocalDateTime dateFacturation;
    private LocalDateTime dateEcheance;

    @Enumerated(EnumType.STRING)
    private StatutFacture statut; // EN_ATTENTE, PAYEE, ANNULEE, RETARD

    private Double montantHT;
    private Double tauxTVA = 20.0;
    private Double montantTVA;
    private Double montantTTC;

    @ManyToOne
    @JoinColumn(name = "client_id")
    private Client client;

    @ManyToOne
    @JoinColumn(name = "commande_id")
    private _Order commande;

    @ManyToOne
    @JoinColumn(name = "paiement_id")
    private Payment paiement;

    // Adresse de facturation
    private String adresseFacturation;
    private String villeFacturation;
    private String codePostalFacturation;
    private String paysFacturation = "France";

    @ElementCollection
    @CollectionTable(name = "facture_lignes", joinColumns = @JoinColumn(name = "facture_id"))
    private List<LigneFacture> lignes;

    private String notes; // Notes supplémentaires

    @PrePersist
    public void prePersist() {
        dateFacturation = LocalDateTime.now();
        if (dateEcheance == null) {
            dateEcheance = dateFacturation.plusDays(30);
        }
        genererNumeroFacture();
        calculerMontants();
    }

    public void genererNumeroFacture() {
        if (this.numeroFacture == null) {
            String annee = String.valueOf(LocalDateTime.now().getYear());
            // Un id = 0 signifie qu'il n'a pas encore été généré par la base
            if (this.id > 0) {
                this.numeroFacture = "FACT-" + annee + "-" + String.format("%04d", this.id);
            } else {
                // ID sera généré par la base de données
                this.numeroFacture = "FACT-" + annee + "-TEMP";
            }
        }
    }

    public void calculerMontants() {
        if (lignes != null && !lignes.isEmpty()) {
            this.montantHT = lignes.stream()
                    .mapToDouble(LigneFacture::getMontantTotalHT)
                    .sum();
        }
        this.montantTVA = (montantHT * tauxTVA) / 100;
        this.montantTTC = montantHT + montantTVA;
    }
}