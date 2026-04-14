package com.example.marketshop.controllers;

import com.example.marketshop.models.Payment;
import com.example.marketshop.request.PaymentRequest;
import com.example.marketshop.request.PaymentResponse;
import com.example.marketshop.services.PaymentService;
import com.example.marketshop.services.StripeWebhookService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PaymentController {

    private final PaymentService paymentService;
    private final StripeWebhookService stripeWebhookService;
    private final ObjectMapper objectMapper;

    @PostMapping("/create-payment-intent")
    public ResponseEntity<?> createPaymentIntent(@RequestBody PaymentRequest paymentRequest) {
        try {
            PaymentResponse response = paymentService.createPaymentIntent(paymentRequest);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", true,
                            "message", e.getMessage(),
                            "status", "error"
                    ));
        }
    }

    @PostMapping("/test")
    public ResponseEntity<?> testPayment() {
        try {
            PaymentResponse response = paymentService.createTestPaymentIntent();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", true,
                            "message", e.getMessage(),
                            "status", "error"
                    ));
        }
    }

    @PostMapping("/confirm/{paymentIntentId}")
    public ResponseEntity<?> confirmPayment(@PathVariable String paymentIntentId) {
        try {
            Payment payment = paymentService.confirmPayment(paymentIntentId);
            return ResponseEntity.ok(payment);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", true,
                            "message", e.getMessage()
                    ));
        }
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleStripeWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader) {

        System.out.println("=== WEBHOOK ENDPOINT CALLED ===");
        System.out.println("Signature Header: " + (sigHeader != null ? sigHeader : "NULL"));
        System.out.println("Payload preview: " +
                (payload.length() > 200 ? payload.substring(0, 200) + "..." : payload));

        try {

            boolean isTest = sigHeader == null || sigHeader.isEmpty() ||
                    (sigHeader != null && (
                            sigHeader.startsWith("test_") ||
                                    sigHeader.contains("test_signature") ||
                                    sigHeader.startsWith("t=")
                    ));

            if (isTest) {
                System.out.println("🧪 Test webhook detected");
                // Traiter comme un webhook de test
                return handleTestWebhook(payload);
            }

            stripeWebhookService.handleWebhook(payload, sigHeader);
            return ResponseEntity.ok("Webhook processed successfully");

        } catch (Exception e) {
            System.err.println("❌ Webhook error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Webhook error: " + e.getMessage());
        }
    }


    private ResponseEntity<String> handleTestWebhook(String payload) {
        System.out.println("🧪 Handling test webhook (no signature verification)");

        try {

            JsonNode jsonNode = objectMapper.readTree(payload);

            String eventType = jsonNode.has("type") ?
                    jsonNode.get("type").asText() : "unknown";

            System.out.println("Test event type: " + eventType);


            if (jsonNode.has("data") && jsonNode.get("data").has("object")) {
                JsonNode objectNode = jsonNode.get("data").get("object");

                if (objectNode.has("id")) {
                    String paymentIntentId = objectNode.get("id").asText();
                    String status = objectNode.has("status") ?
                            objectNode.get("status").asText() : "unknown";

                    System.out.println("Processing test payment: " + paymentIntentId +
                            " with status: " + status);


                    if ("payment_intent.succeeded".equals(eventType) || "succeeded".equals(status)) {
                        try {

                            Payment payment = paymentService.confirmPayment(paymentIntentId);
                            return ResponseEntity.ok("Test webhook processed successfully. Payment confirmed: " +
                                    payment.getId());
                        } catch (Exception e) {

                            System.out.println("ℹ️ Payment not found, simulating creation");
                            return ResponseEntity.ok("Test webhook processed (simulation). Payment intent: " +
                                    paymentIntentId + " - Status: " + status);
                        }
                    }
                }
            }

            return ResponseEntity.ok("Test webhook received (no specific action taken)");

        } catch (Exception e) {
            System.err.println("❌ Error processing test webhook: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Test webhook error: " + e.getMessage());
        }
    }


    @PostMapping("/webhook-test")
    public ResponseEntity<String> handleTestWebhookEndpoint(@RequestBody String payload) {
        System.out.println("🧪 Public test webhook endpoint called");
        return handleTestWebhook(payload);
    }

    @PostMapping("/simulate-webhook")
    public ResponseEntity<String> simulateWebhook(
            @RequestParam String paymentIntentId,
            @RequestParam(defaultValue = "succeeded") String status) {

        System.out.println("🎭 Simulating webhook for: " + paymentIntentId);


        String simulatedPayload = String.format(
                "{\"id\":\"evt_sim_%s\",\"object\":\"event\",\"type\":\"payment_intent.%s\",\"data\":{\"object\":{\"id\":\"%s\",\"status\":\"%s\",\"amount\":2200,\"currency\":\"eur\",\"metadata\":{\"order_id\":\"1\",\"client_id\":\"2\"}}}}",
                UUID.randomUUID().toString().substring(0, 8),
                status,
                paymentIntentId,
                status
        );

        try {

            stripeWebhookService.handleWebhook(simulatedPayload, "t=1234567890,v1=simulated_signature_" + UUID.randomUUID());
            return ResponseEntity.ok("Simulated webhook sent for: " + paymentIntentId);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Simulation error: " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPayment(@PathVariable Long id) {
        try {
            Payment payment = paymentService.getPaymentById(id);
            return ResponseEntity.ok(payment);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error", true,
                            "message", e.getMessage()
                    ));
        }
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<?> getClientPayments(@PathVariable Long clientId) {
        try {
            List<Payment> payments = paymentService.getPaymentsByClient(clientId);
            return ResponseEntity.ok(payments);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", true,
                            "message", e.getMessage()
                    ));
        }
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<?> getOrderPayments(@PathVariable Long orderId) {
        try {
            List<Payment> payments = paymentService.getPaymentsByOrder(orderId);
            return ResponseEntity.ok(payments);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", true,
                            "message", e.getMessage()
                    ));
        }
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<?> refundPayment(@PathVariable Long id) {
        try {
            Payment payment = paymentService.refundPayment(id);
            return ResponseEntity.ok(payment);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", true,
                            "message", e.getMessage()
                    ));
        }
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, String>> getStatus() {
        return ResponseEntity.ok(Map.of(
                "status", "active",
                "service", "Stripe Payment API",
                "currency", "EUR"
        ));
    }
}