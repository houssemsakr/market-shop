package com.example.marketshop.services;

import com.example.marketshop.models.*;
import com.example.marketshop.repositories.ClientRepository;
import com.example.marketshop.repositories.FactureRepository;
import com.example.marketshop.repositories.PaymentRepository;
import com.example.marketshop.repositories._OrderRepository;
import com.example.marketshop.request.FactureRequest;
import com.example.marketshop.request.LigneFactureRequest;
import com.example.marketshop.utils.PDFGeneratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FactureService {

    private final FactureRepository factureRepository;
    private final PDFGeneratorService pdfGeneratorService;
    private final _OrderRepository orderRepository;
    private final ClientRepository clientRepository;
    private final PaymentRepository paymentRepository;

    @Transactional
    public Facture creerFacture(FactureRequest request) {
        // Récupérer les entités associées
        _Order commande = orderRepository.findById(request.getCommandeId())
                .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

        Client client = clientRepository.findById(request.getClientId())
                .orElseThrow(() -> new RuntimeException("Client non trouvé"));

        Payment paiement = request.getPaiementId() != null ?
                paymentRepository.findById(request.getPaiementId())
                        .orElse(null) : null;

        // Vérifier que le client correspond à la commande
        if (commande.getClient().getId() != client.getId()) {
            throw new RuntimeException("Le client ne correspond pas à la commande");
        }

        // Créer la facture
        Facture facture = new Facture();
        facture.setClient(client);
        facture.setCommande(commande);
        facture.setPaiement(paiement);


        facture.setAdresseFacturation(request.getAdresseFacturation());
        facture.setVilleFacturation(request.getVilleFacturation());
        facture.setCodePostalFacturation(request.getCodePostalFacturation());
        facture.setPaysFacturation(request.getPaysFacturation());

        // Définir le statut
        facture.setStatut(StatutFacture.EN_ATTENTE);


        List<LigneFacture> lignes = request.getLignes().stream()
                .map(this::convertToLigneFacture)
                .collect(Collectors.toList());

        facture.setLignes(lignes);

        // Calculer les montants
        facture.calculerMontants();

        // Générer le numéro de facture
        facture.genererNumeroFacture();

        return factureRepository.save(facture);
    }

    // Méthode de conversion
    private LigneFacture convertToLigneFacture(LigneFactureRequest request) {
        return new LigneFacture(
                request.getDescription(),
                request.getQuantite(),
                request.getPrixUnitaireHT(),
                request.getTauxTVA(),
                request.getUnite()
        );
    }

    @Transactional
    public Facture genererFactureDepuisCommande(Long commandeId, Long paiementId) {
        _Order commande = orderRepository.findById(commandeId)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

        Payment paiement = paiementId != null ?
                paymentRepository.findById(paiementId)
                        .orElseThrow(() -> new RuntimeException("Paiement non trouvé")) : null;

        // Vérifier si une facture existe déjà
        List<Facture> facturesExistantes = factureRepository.findByCommandeId(commandeId);
        if (!facturesExistantes.isEmpty()) {
            throw new RuntimeException("Une facture existe déjà pour cette commande");
        }

        // Vérifier que la commande a des articles
        if (commande.getOrderItems() == null || commande.getOrderItems().isEmpty()) {
            throw new RuntimeException("La commande ne contient aucun article");
        }


        List<LigneFacture> lignes = commande.getOrderItems().stream()
                .map(orderItem -> {
                    Products product = orderItem.getProduct();
                    String description = product != null ? product.getName() : "Produit inconnu";
                    Double prixUnitaire = orderItem.getUnitPrice() != null ?
                            orderItem.getUnitPrice() :
                            (product != null ? product.getPrice() : 0.0);

                    return new LigneFacture(
                            description,
                            orderItem.getQuantity() != null ? orderItem.getQuantity() : 1,
                            prixUnitaire,
                            20.0,
                            "pièce"
                    );
                })
                .collect(Collectors.toList());

        // Créer la facture
        Facture facture = new Facture();
        facture.setClient(commande.getClient());
        facture.setCommande(commande);
        facture.setPaiement(paiement);
        facture.setLignes(lignes);

        // Déterminer le statut
        if (paiement != null && "succeeded".equals(paiement.getStatus())) {
            facture.setStatut(StatutFacture.PAYEE);
        } else {
            facture.setStatut(StatutFacture.EN_ATTENTE);
        }


        facture.setAdresseFacturation(commande.getNeighborhood());
        facture.setVilleFacturation(commande.getCity());
        facture.setCodePostalFacturation(commande.getPost());
        facture.setPaysFacturation("France");

        facture.calculerMontants();
        facture.genererNumeroFacture();

        return factureRepository.save(facture);
    }

    @Transactional
    public Facture genererFactureAutomatique(Long commandeId) {
        _Order commande = orderRepository.findById(commandeId)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

        // Vérifier si la commande est payée
        if (!"paid".equals(commande.getStatus()) && !"payée".equals(commande.getStatus())) {
            throw new RuntimeException("La facture ne peut être générée que pour une commande payée");
        }

        // Trouver le paiement associé à la commande
        List<Payment> paiements = paymentRepository.findByOrderId(commandeId);
        Payment paiement = paiements.stream()
                .filter(p -> "succeeded".equals(p.getStatus()))
                .findFirst()
                .orElse(null);


        List<Facture> facturesExistantes = factureRepository.findByCommandeId(commandeId);
        if (!facturesExistantes.isEmpty()) {

            return facturesExistantes.get(0);
        }

        return genererFactureDepuisCommande(commandeId, paiement != null ? paiement.getId() : null);
    }

    public byte[] genererPDFFacture(Long factureId) {
        Facture facture = getFactureById(factureId);
        return pdfGeneratorService.genererFacturePDF(facture);
    }

    public Facture getFactureById(Long id) {
        return factureRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Facture non trouvée avec l'ID : " + id));
    }

    public Facture getFactureByNumero(String numeroFacture) {
        return factureRepository.findByNumeroFacture(numeroFacture)
                .orElseThrow(() -> new RuntimeException("Facture non trouvée avec le numéro : " + numeroFacture));
    }

    public List<Facture> getFacturesByClient(Long clientId) {
        return factureRepository.findByClientId(clientId);
    }

    public List<Facture> getFacturesByStatut(StatutFacture statut) {
        return factureRepository.findByStatut(statut);
    }

    public List<Facture> getFacturesEnRetard() {
        LocalDateTime maintenant = LocalDateTime.now();
        return factureRepository.findByDateEcheanceBeforeAndStatutNot(maintenant, StatutFacture.PAYEE);
    }

    @Transactional
    public Facture mettreAJourStatut(Long factureId, StatutFacture nouveauStatut) {
        Facture facture = getFactureById(factureId);
        facture.setStatut(nouveauStatut);
        return factureRepository.save(facture);
    }

    @Transactional
    public void supprimerFacture(Long id) {
        Facture facture = getFactureById(id);
        if (facture.getStatut() == StatutFacture.PAYEE) {
            throw new RuntimeException("Impossible de supprimer une facture déjà payée");
        }
        factureRepository.delete(facture);
    }

    public Double getChiffreAffairesMensuel(int annee, int mois) {
        LocalDateTime debut = LocalDateTime.of(annee, mois, 1, 0, 0);
        LocalDateTime fin = debut.plusMonths(1);
        return factureRepository.getChiffreAffairesPeriode(debut, fin);
    }

    @Transactional
    public Facture ajouterLigneFacture(Long factureId, LigneFactureRequest ligneRequest) {
        Facture facture = getFactureById(factureId);

        // Vérifier si la facture est modifiable
        if (facture.getStatut() == StatutFacture.PAYEE || facture.getStatut() == StatutFacture.ANNULEE) {
            throw new RuntimeException("Impossible de modifier une facture " + facture.getStatut());
        }

        LigneFacture nouvelleLigne = convertToLigneFacture(ligneRequest);
        facture.getLignes().add(nouvelleLigne);
        facture.calculerMontants();

        return factureRepository.save(facture);
    }

    @Transactional
    public Facture supprimerLigneFacture(Long factureId, int indexLigne) {
        Facture facture = getFactureById(factureId);

        // Vérifier si la facture est modifiable
        if (facture.getStatut() == StatutFacture.PAYEE || facture.getStatut() == StatutFacture.ANNULEE) {
            throw new RuntimeException("Impossible de modifier une facture " + facture.getStatut());
        }

        if (indexLigne < 0 || indexLigne >= facture.getLignes().size()) {
            throw new RuntimeException("Index de ligne invalide");
        }

        facture.getLignes().remove(indexLigne);
        facture.calculerMontants();

        return factureRepository.save(facture);
    }

    public Facture getFactureByCommande(Long commandeId) {
        List<Facture> factures = factureRepository.findByCommandeId(commandeId);
        if (factures.isEmpty()) {
            return null;
        }
        return factures.get(0);
    }

    @Transactional
    public void genererFacturesAutomatiquesPourCommandesPayees() {
        // Récupérer toutes les commandes payées sans facture
        List<_Order> commandesPayees = orderRepository.findByStatusIn(List.of("paid", "payée"));

        for (_Order commande : commandesPayees) {
            List<Facture> facturesExistantes = factureRepository.findByCommandeId(commande.getId());
            if (facturesExistantes.isEmpty()) {
                try {
                    genererFactureAutomatique(commande.getId());
                    System.out.println("Facture générée pour la commande #" + commande.getId());
                } catch (Exception e) {
                    System.err.println("Erreur lors de la génération de la facture pour la commande #" +
                            commande.getId() + ": " + e.getMessage());
                }
            }
        }
    }
}