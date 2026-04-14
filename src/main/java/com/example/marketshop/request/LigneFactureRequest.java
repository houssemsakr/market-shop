package com.example.marketshop.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LigneFactureRequest {
    private String description;
    private Integer quantite;
    private Double prixUnitaireHT;
    private Double tauxTVA = 20.0;
    private String unite = "pièce";
}