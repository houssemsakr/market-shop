package com.example.marketshop.response;

import com.example.marketshop.models.StatutFacture;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FactureResponse {
    private Long id;
    private String numeroFacture;
    private LocalDateTime dateFacturation;
    private LocalDateTime dateEcheance;
    private StatutFacture statut;
    private Double montantHT;
    private Double montantTVA;
    private Double montantTTC;
    private String clientNom;
    private String commandeReference;
    private String downloadUrl;
}
