package com.example.marketshop.models;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LigneFacture {

    private String description;
    private Integer quantite;
    private Double prixUnitaireHT;
    private Double tauxTVA;
    private String unite; // pièce, kg, mètre, etc.

    public Double getMontantHT() {
        return quantite * prixUnitaireHT;
    }

    public Double getMontantTVA() {
        return getMontantHT() * (tauxTVA / 100);
    }

    public Double getMontantTotalHT() {
        return getMontantHT();
    }

    public Double getMontantTotalTTC() {
        return getMontantHT() + getMontantTVA();
    }
}