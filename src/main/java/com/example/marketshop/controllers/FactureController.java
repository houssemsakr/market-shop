package com.example.marketshop.controllers;

import com.example.marketshop.models.Facture;
import com.example.marketshop.models.StatutFacture;
import com.example.marketshop.request.FactureRequest;
import com.example.marketshop.response.FactureResponse;
import com.example.marketshop.services.FactureService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/factures")
@RequiredArgsConstructor
public class FactureController {

    private final FactureService factureService;

    @PostMapping
    public ResponseEntity<FactureResponse> creerFacture(@RequestBody FactureRequest request) {
        Facture facture = factureService.creerFacture(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(facture));
    }

    @PostMapping("/depuis-commande/{commandeId}")
    public ResponseEntity<FactureResponse> genererDepuisCommande(
            @PathVariable Long commandeId,
            @RequestParam(required = false) Long paiementId) {
        Facture facture = factureService.genererFactureDepuisCommande(commandeId, paiementId);
        return ResponseEntity.ok(mapToResponse(facture));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FactureResponse> getFacture(@PathVariable Long id) {
        Facture facture = factureService.getFactureById(id);
        return ResponseEntity.ok(mapToResponse(facture));
    }

    @GetMapping("/numero/{numero}")
    public ResponseEntity<FactureResponse> getFactureParNumero(@PathVariable String numero) {
        Facture facture = factureService.getFactureByNumero(numero);
        return ResponseEntity.ok(mapToResponse(facture));
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<FactureResponse>> getFacturesClient(@PathVariable Long clientId) {
        List<Facture> factures = factureService.getFacturesByClient(clientId);
        List<FactureResponse> responses = factures.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }
    @GetMapping("/commande/{commandeId}")
    public ResponseEntity<FactureResponse> getFactureByCommande(@PathVariable Long commandeId) {
        // Vérifier que l'utilisateur a le droit d'accéder à cette commande
        Facture facture = factureService.getFactureByCommande(commandeId);
        if (facture == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(mapToResponse(facture));
    }
    @GetMapping("/statut/{statut}")
    public ResponseEntity<List<FactureResponse>> getFacturesParStatut(@PathVariable StatutFacture statut) {
        List<Facture> factures = factureService.getFacturesByStatut(statut);
        List<FactureResponse> responses = factures.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/retard")
    public ResponseEntity<List<FactureResponse>> getFacturesEnRetard() {
        List<Facture> factures = factureService.getFacturesEnRetard();
        List<FactureResponse> responses = factures.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<Resource> telechargerPDF(@PathVariable Long id) {
        byte[] pdfContent = factureService.genererPDFFacture(id);

        ByteArrayResource resource = new ByteArrayResource(pdfContent);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"facture-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdfContent.length)
                .body(resource);
    }

    @PutMapping("/{id}/statut")
    public ResponseEntity<FactureResponse> mettreAJourStatut(
            @PathVariable Long id,
            @RequestParam StatutFacture nouveauStatut) {
        Facture facture = factureService.mettreAJourStatut(id, nouveauStatut);
        return ResponseEntity.ok(mapToResponse(facture));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerFacture(@PathVariable Long id) {
        factureService.supprimerFacture(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/chiffre-affaires")
    public ResponseEntity<Double> getChiffreAffaires(
            @RequestParam int annee,
            @RequestParam int mois) {
        Double chiffreAffaires = factureService.getChiffreAffairesMensuel(annee, mois);
        return ResponseEntity.ok(chiffreAffaires);
    }

    private FactureResponse mapToResponse(Facture facture) {
        FactureResponse response = new FactureResponse();
        response.setId(facture.getId());
        response.setNumeroFacture(facture.getNumeroFacture());
        response.setDateFacturation(facture.getDateFacturation());
        response.setDateEcheance(facture.getDateEcheance());
        response.setStatut(facture.getStatut());
        response.setMontantHT(facture.getMontantHT());
        response.setMontantTVA(facture.getMontantTVA());
        response.setMontantTTC(facture.getMontantTTC());

        if (facture.getClient() != null) {
            // CORRECTION : Utiliser getFullName() et getEmail()
            response.setClientNom(facture.getClient().getFullName());

        }

        if (facture.getCommande() != null) {
            response.setCommandeReference("CMD-" + facture.getCommande().getId());
        }

        // URL pour télécharger le PDF
        response.setDownloadUrl("/factures/" + facture.getId() + "/pdf");

        return response;
    }
}