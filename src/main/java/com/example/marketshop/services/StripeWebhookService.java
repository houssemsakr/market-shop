package com.example.marketshop.services;

import com.example.marketshop.models.Payment;
import com.example.marketshop.repositories.PaymentRepository;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StripeWebhookService {

    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    public void handleWebhook(String payload, String sigHeader) {
        try {
            // Vérifier la signature du webhook
            Event event = Webhook.constructEvent(payload, sigHeader, webhookSecret);

            // Désérialiser l'objet de l'événement
            EventDataObjectDeserializer dataObjectDeserializer = event.getDataObjectDeserializer();
            StripeObject stripeObject = null;
            if (dataObjectDeserializer.getObject().isPresent()) {
                stripeObject = dataObjectDeserializer.getObject().get();
            }

            // Traiter différents types d'événements
            switch (event.getType()) {
                case "payment_intent.succeeded":
                    PaymentIntent paymentIntent = (PaymentIntent) stripeObject;
                    handlePaymentIntentSucceeded(paymentIntent);
                    break;

                case "payment_intent.payment_failed":
                    PaymentIntent failedPaymentIntent = (PaymentIntent) stripeObject;
                    handlePaymentIntentFailed(failedPaymentIntent);
                    break;

                case "payment_intent.canceled":
                    PaymentIntent canceledPaymentIntent = (PaymentIntent) stripeObject;
                    handlePaymentIntentCanceled(canceledPaymentIntent);
                    break;

                default:
                    System.out.println("Unhandled event type: " + event.getType());
            }

        } catch (SignatureVerificationException e) {
            throw new RuntimeException("Signature verification failed", e);
        }
    }

    private void handlePaymentIntentSucceeded(PaymentIntent paymentIntent) {
        paymentService.confirmPayment(paymentIntent.getId());
        System.out.println("Payment succeeded: " + paymentIntent.getId());
    }

    private void handlePaymentIntentFailed(PaymentIntent paymentIntent) {
        Payment payment = paymentRepository.findByStripePaymentId(paymentIntent.getId())
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        payment.setStatus("failed");
        paymentRepository.save(payment);

        // Mettre à jour la commande
        if (payment.getOrder() != null) {
            payment.getOrder().setStatus("payment_failed");

        }

        System.out.println("Payment failed: " + paymentIntent.getId());
    }

    private void handlePaymentIntentCanceled(PaymentIntent paymentIntent) {
        Payment payment = paymentRepository.findByStripePaymentId(paymentIntent.getId())
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        payment.setStatus("canceled");
        paymentRepository.save(payment);

        System.out.println("Payment canceled: " + paymentIntent.getId());
    }
}