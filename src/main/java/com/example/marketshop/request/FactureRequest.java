package com.example.marketshop.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FactureRequest {
    private Long clientId;
    private Long commandeId;
    private Long paiementId;
    private String adresseFacturation;
    private String villeFacturation;
    private String codePostalFacturation;
    private String paysFacturation = "France";
    private List<LigneFactureRequest> lignes;
    private String notes;
}