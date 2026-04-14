package com.example.marketshop.services;

import com.example.marketshop.models.Client;
import com.example.marketshop.models.OrderItem;
import com.example.marketshop.models.Payment;
import com.example.marketshop.models._Order;
import com.example.marketshop.repositories.ClientRepository;
import com.example.marketshop.repositories.PaymentRepository;
import com.example.marketshop.repositories._OrderRepository;
import com.example.marketshop.request.PaymentRequest;
import com.example.marketshop.request.PaymentResponse;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final _OrderRepository orderRepository;
    private final ClientRepository clientRepository;
    private final NotificationService notificationService;

    @Value("${stripe.secret.key}")
    private String stripeSecretKey;

    @Value("${stripe.currency:eur}")
    private String currency;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String appFrontendUrl;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
    }


    @Transactional
    public PaymentResponse createPaymentIntent(PaymentRequest paymentRequest) {
        try {
            // ==================== 1. VALIDATION DES DONNÉES ====================
            if (paymentRequest.getOrderId() == null) {
                throw new RuntimeException("Order ID est requis");
            }

            if (paymentRequest.getClientId() == null) {
                throw new RuntimeException("Client ID est requis");
            }

            // Récupérer la commande
            _Order order = orderRepository.findById(paymentRequest.getOrderId())
                    .orElseThrow(() -> new RuntimeException(
                            "Commande non trouvée avec l'ID: " + paymentRequest.getOrderId()
                    ));

            // Vérifier que la commande a des articles
            if (order.getOrderItems() == null || order.getOrderItems().isEmpty()) {
                throw new RuntimeException(
                        "La commande ID " + order.getId() + " n'a pas d'articles associés"
                );
            }

            // Récupérer le client
            Client client = clientRepository.findById(paymentRequest.getClientId())
                    .orElseThrow(() -> new RuntimeException(
                            "Client non trouvé avec l'ID: " + paymentRequest.getClientId()
                    ));

            if (order.getClient() == null || !order.getClient().equals(client)) {
                throw new RuntimeException(
                        "Le client ne correspond pas à la commande"
                );
            }

            // ==================== 2. CALCUL DU MONTANT ====================
            Double amount = order.getTotalAmount();

            if (amount == null || amount <= 0) {
                throw new RuntimeException(
                        "Le montant doit être supérieur à 0. Montant actuel: " + amount
                );
            }

            // Convertir en centimes (Stripe travaille en plus petite unité de la devise)
            Long amountInCents = (long) (amount * 100);

            // ==================== 3. PRÉPARATION DES MÉTADONNÉES ====================
            Map<String, String> metadata = new HashMap<>();
            metadata.put("order_id", String.valueOf(order.getId()));
            metadata.put("client_username", client.getUsername() != null ? client.getUsername() : "N/A");
            metadata.put("order_items_count", String.valueOf(order.getOrderItems().size()));
            metadata.put("total_amount", amount.toString());

            // Ajouter les produits dans les métadonnées
            StringBuilder productsInfo = new StringBuilder();
            for (int i = 0; i < Math.min(order.getOrderItems().size(), 5); i++) {
                OrderItem item = order.getOrderItems().get(i);
                if (item.getProduct() != null) {
                    productsInfo.append(item.getProduct().getName())
                            .append(" (x").append(item.getQuantity()).append(")");
                    if (i < Math.min(order.getOrderItems().size(), 5) - 1) {
                        productsInfo.append(", ");
                    }
                }
            }
            metadata.put("products", productsInfo.toString());


            // ==================== 4. CRÉATION DU PAYMENT INTENT ====================
            PaymentIntentCreateParams.Builder paramsBuilder = PaymentIntentCreateParams.builder()
                    .setAmount(amountInCents)
                    .setCurrency(currency.toLowerCase())
                    .putAllMetadata(metadata)
                    .setDescription("Paiement pour la commande #" + order.getId());

            // Logique de gestion du payment method
            boolean hasPaymentMethod = paymentRequest.getPaymentMethodId() != null
                    && !paymentRequest.getPaymentMethodId().trim().isEmpty();

            if (hasPaymentMethod) {

                paramsBuilder
                        .setPaymentMethod(paymentRequest.getPaymentMethodId())
                        .setConfirm(true)
                        .setReturnUrl(appFrontendUrl + "/payment/return")
                        .setConfirmationMethod(PaymentIntentCreateParams.ConfirmationMethod.AUTOMATIC);

                System.out.println("Création PaymentIntent avec paymentMethodId: " +
                        paymentRequest.getPaymentMethodId());
            } else {

                paramsBuilder.setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true)
                                .build()
                );

                System.out.println("Création PaymentIntent avec Automatic Payment Methods");
            }

            PaymentIntentCreateParams params = paramsBuilder.build();

            // ==================== 5. APPEL À L'API STRIPE ====================
            PaymentIntent paymentIntent = PaymentIntent.create(params);

            System.out.println("✅ PaymentIntent créé avec succès:");
            System.out.println("   - ID: " + paymentIntent.getId());
            System.out.println("   - Status: " + paymentIntent.getStatus());
            System.out.println("   - Client Secret: " + paymentIntent.getClientSecret());
            System.out.println("   - Amount: " + paymentIntent.getAmount() + " " + paymentIntent.getCurrency());

            // ==================== 6. SAUVEGARDE EN BASE ====================
            Payment payment = new Payment();
            payment.setStripePaymentId(paymentIntent.getId());
            payment.setAmount(amount);
            payment.setCurrency(currency);
            payment.setStatus(paymentIntent.getStatus());
            payment.setPaymentMethod(
                    paymentRequest.getPaymentMethodType() != null ?
                            paymentRequest.getPaymentMethodType() : "card"
            );
            payment.setOrder(order);
            payment.setClient(client);
            payment.setPaymentDate(LocalDateTime.now());

            paymentRepository.save(payment);

            // ==================== 7. MISE À JOUR DE LA COMMANDE ====================
            if (order.getStatus() == null) {
                order.setStatus("created");
            }

            // Mettre à jour le statut selon le statut Stripe
            switch (paymentIntent.getStatus()) {
                case "requires_payment_method":
                    order.setStatus("awaiting_payment_method");
                    break;
                case "requires_confirmation":
                    order.setStatus("requires_confirmation");
                    break;
                case "requires_action":
                    order.setStatus("requires_customer_action");
                    break;
                case "processing":
                    order.setStatus("processing");
                    break;
                case "requires_capture":
                    order.setStatus("requires_capture");
                    break;
                case "canceled":
                    order.setStatus("canceled");
                    break;
                case "succeeded":
                    order.setStatus("paid");
                    break;
                default:
                    order.setStatus("payment_" + paymentIntent.getStatus());
            }

            orderRepository.save(order);

            // ==================== 8. PRÉPARATION DE LA RÉPONSE ====================
            String message = "Payment intent créé avec succès";
            if ("requires_action".equals(paymentIntent.getStatus())) {
                message += ". Requiert une action supplémentaire (ex: 3D Secure).";
            } else if ("requires_payment_method".equals(paymentIntent.getStatus())) {
                message += ". Veuillez fournir une méthode de paiement.";
            }

            return new PaymentResponse(
                    paymentIntent.getClientSecret(),
                    paymentIntent.getId(),
                    paymentIntent.getStatus(),
                    message,
                    amount,
                    currency
            );

        } catch (StripeException e) {
            // Log détaillé de l'erreur
            System.err.println("❌ ERREUR STRIPE DÉTAILLÉE:");
            System.err.println("   - Message: " + e.getMessage());
            System.err.println("   - Request ID: " + e.getRequestId());
            System.err.println("   - Code: " + e.getStripeError().getCode());
            System.err.println("   - Type: " + e.getStripeError().getType());
            System.err.println("   - Param: " + e.getStripeError().getParam());

            throw new RuntimeException("Erreur lors de la création du paiement: " +
                    e.getStripeError().getMessage());
        } catch (Exception e) {
            System.err.println("❌ ERREUR GÉNÉRALE: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Erreur interne: " + e.getMessage());
        }
    }

    // ==================== MÉTHODES AUXILIAIRES ====================

    @Transactional
    public Payment confirmPayment(String paymentIntentId) {
        try {
            PaymentIntent paymentIntent = PaymentIntent.retrieve(paymentIntentId);

            Payment payment = paymentRepository.findByStripePaymentId(paymentIntentId)
                    .orElseThrow(() -> new RuntimeException(
                            "Paiement non trouvé avec Stripe ID: " + paymentIntentId
                    ));

            // Mettre à jour le statut
            payment.setStatus(paymentIntent.getStatus());
            payment.setPaymentDate(LocalDateTime.now());
            paymentRepository.save(payment);

            // Mettre à jour la commande
            _Order order = payment.getOrder();
            if ("succeeded".equals(paymentIntent.getStatus())) {
                order.setStatus("paid");
            } else if ("requires_action".equals(paymentIntent.getStatus())) {
                order.setStatus("requires_customer_action");
            } else {
                order.setStatus("payment_" + paymentIntent.getStatus());
            }
            orderRepository.save(order);

            return payment;

        } catch (StripeException e) {
            throw new RuntimeException("Erreur Stripe lors de la confirmation: " + e.getMessage());
        }
    }

    public Payment getPaymentByStripeId(String stripePaymentId) {
        return paymentRepository.findByStripePaymentId(stripePaymentId)
                .orElseThrow(() -> new RuntimeException(
                        "Paiement non trouvé avec Stripe ID: " + stripePaymentId
                ));
    }

    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Paiement non trouvé avec ID: " + id));
    }

    public List<Payment> getPaymentsByClient(Long clientId) {
        return paymentRepository.findByClientId(clientId);
    }

    public List<Payment> getPaymentsByOrder(Long orderId) {
        return paymentRepository.findByOrderId(orderId);
    }

    @Transactional
    public Payment refundPayment(Long paymentId) {
        try {
            Payment payment = getPaymentById(paymentId);

            // Vérifier si le paiement peut être remboursé
            if (!"succeeded".equals(payment.getStatus())) {
                throw new RuntimeException(
                        "Seuls les paiements réussis peuvent être remboursés. " +
                                "Statut actuel: " + payment.getStatus()
                );
            }

            // Créer le remboursement Stripe
            com.stripe.model.Refund refund = com.stripe.model.Refund.create(
                    com.stripe.param.RefundCreateParams.builder()
                            .setPaymentIntent(payment.getStripePaymentId())
                            .build()
            );

            // Mettre à jour le paiement
            payment.setStatus("refunded");
            paymentRepository.save(payment);

            // Mettre à jour la commande
            _Order order = payment.getOrder();
            order.setStatus("refunded");
            orderRepository.save(order);

            return payment;

        } catch (StripeException e) {
            throw new RuntimeException("Erreur lors du remboursement: " + e.getMessage());
        }
    }

    // Méthode utilitaire pour tester Stripe rapidement
    public PaymentResponse createTestPaymentIntent() {
        try {
            // Créer un PaymentIntent de test simple
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(2000L) // 20.00 EUR
                    .setCurrency("eur")
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .build()
                    )
                    .putMetadata("test", "true")
                    .putMetadata("description", "Paiement de test")
                    .build();

            PaymentIntent paymentIntent = PaymentIntent.create(params);

            return new PaymentResponse(
                    paymentIntent.getClientSecret(),
                    paymentIntent.getId(),
                    paymentIntent.getStatus(),
                    "Payment intent de test créé avec succès",
                    20.0,
                    "eur"
            );

        } catch (StripeException e) {
            throw new RuntimeException("Erreur test Stripe: " + e.getMessage());
        }
    }
}