package com.example.marketshop.services;

import com.example.marketshop.models.Client;
import com.example.marketshop.models.Products;
import com.example.marketshop.models._Order;
import com.example.marketshop.repositories.ClientRepository;
import com.example.marketshop.repositories.ProductsRepository;
import com.example.marketshop.repositories._OrderRepository;
import com.example.marketshop.request.OrderRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class _OrderService {

    @Autowired
    private _OrderRepository orderRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private ProductsRepository productsRepository;

    @Autowired
    private NotificationService notificationService;

    // CREATE
    @Transactional
    public _Order createOrder(_Order order) {
        if (order.getCity() == null || order.getCity().trim().isEmpty()) {
            throw new IllegalArgumentException("La ville est obligatoire");
        }

        _Order savedOrder = orderRepository.save(order);

        // Envoyer notification de création de commande
        if (savedOrder.getClient() != null) {
            String orderNumber = generateOrderNumber(savedOrder.getId());
            notificationService.notifyOrderStatusChange(
                    savedOrder.getClient().getId(),
                    savedOrder.getId(),
                    "created",
                    orderNumber
            );
        }

        return savedOrder;
    }

    // READ - Toutes les commandes
    public List<_Order> getAllOrders() {
        return orderRepository.findAll();
    }

    // Obtenir une commande par ID
    public _Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Commande non trouvée avec l'ID : " + id));
    }

    // UPDATE - Mise à jour standard
    @Transactional
    public _Order updateOrder(Long id, _Order orderDetails) {
        _Order existingOrder = getOrderById(id);

        // Mise à jour des champs
        if (orderDetails.getCity() != null) {
            existingOrder.setCity(orderDetails.getCity());
        }
        if (orderDetails.getNeighborhood() != null) {
            existingOrder.setNeighborhood(orderDetails.getNeighborhood());
        }
        if (orderDetails.getPost() != null) {
            existingOrder.setPost(orderDetails.getPost());
        }

        return orderRepository.save(existingOrder);
    }

    // UPDATE - Changer le statut de la commande avec notification
    @Transactional
    public _Order updateOrderStatus(Long id, String newStatus) {
        _Order order = getOrderById(id);

        // Sauvegarder l'ancien statut pour vérifier le changement
        String oldStatus = order.getStatus();
        order.setStatus(newStatus);

        _Order updatedOrder = orderRepository.save(order);

        // Envoyer notification seulement si le statut a changé
        if (!oldStatus.equals(newStatus) && order.getClient() != null) {
            String orderNumber = generateOrderNumber(order.getId());
            notificationService.notifyOrderStatusChange(
                    order.getClient().getId(),
                    order.getId(),
                    newStatus,
                    orderNumber
            );
        }

        return updatedOrder;
    }

    // DELETE
    @Transactional
    public void deleteOrder(Long id) {
        _Order order = getOrderById(id);

        // Envoyer notification de suppression
        if (order.getClient() != null) {
            String orderNumber = generateOrderNumber(order.getId());
            notificationService.notifyOrderStatusChange(
                    order.getClient().getId(),
                    order.getId(),
                    "deleted",
                    orderNumber
            );
        }

        orderRepository.delete(order);
    }

    // AJOUTER commande avec client et produit
    @Transactional
    public _Order ajouterOrder(Long idClient, Long idProduct, _Order order) {

        Client client = clientRepository.findById(idClient)
                .orElseThrow(() -> new RuntimeException("Client non trouvé avec l'ID : " + idClient));

        Products product = productsRepository.findById(idProduct)
                .orElseThrow(() -> new RuntimeException("Produit non trouvé avec l'ID : " + idProduct));

        order.setClient(client);
        order.setStatus("en_attente");

        // AJOUT DU PRODUIT VIA OrderItem
        order.addProduct(product, 1); // quantité = 1 (ou récupérée du frontend)

        _Order savedOrder = orderRepository.save(order);

        String orderNumber = generateOrderNumber(savedOrder.getId());
        notificationService.notifyOrderStatusChange(
                client.getId(),
                savedOrder.getId(),
                "created",
                orderNumber
        );

        return savedOrder;
    }


    // Méthode pour obtenir les commandes d'un client
    public List<_Order> getOrdersByClient(Long clientId) {

        long clientIdLong = clientId; // Auto-unboxing de Long à long

        return orderRepository.findAll().stream()
                .filter(order -> order.getClient() != null &&
                        order.getClient().getId() == clientIdLong)
                .toList();
    }

    // Méthode pour obtenir les commandes par statut
    public List<_Order> getOrdersByStatus(String status) {
        return orderRepository.findAll().stream()
                .filter(order -> status.equals(order.getStatus()))
                .toList();
    }



    @Transactional
    public _Order createOrderWithItems(OrderRequestDTO orderRequest) {
        System.out.println("=== createOrderWithItems called ===");
        System.out.println("Order Request: " + orderRequest);
        System.out.println("ClientId: " + orderRequest.getClientId());

        // Valider les données
        if (orderRequest.getCity() == null || orderRequest.getCity().trim().isEmpty()) {
            System.out.println("Validation failed: City is required");
            throw new IllegalArgumentException("La ville est obligatoire");
        }


        Client client;
        try {
            System.out.println("Looking for client with ID/Email: " + orderRequest.getClientId());


            Long clientId = Long.parseLong(orderRequest.getClientId().toString());
            System.out.println("Parsed as Long: " + clientId);

            client = clientRepository.findById(clientId)
                    .orElseThrow(() -> {
                        System.out.println("Client not found with ID: " + clientId);
                        return new RuntimeException("Client non trouvé avec l'ID : " + clientId);
                    });
        } catch (NumberFormatException e) {

            System.out.println("Not a number, searching by email: " + orderRequest.getClientId());
            client = clientRepository.findByEmail(orderRequest.getClientId().toString())
                    .orElseThrow(() -> {
                        System.out.println("Client not found with email: " + orderRequest.getClientId());
                        return new RuntimeException("Client non trouvé avec l'email : " + orderRequest.getClientId());
                    });
        }

        System.out.println("Client found: " + client.getId() + " - " + client.getEmail());

        // Créer la commande
        _Order order = new _Order();
        order.setClient(client);
        order.setCity(orderRequest.getCity());
        order.setNeighborhood(orderRequest.getNeighborhood());
        order.setPost(orderRequest.getPost());
        order.setStatus(orderRequest.getStatus() != null ? orderRequest.getStatus() : "en_attente");

        System.out.println("Order created: " + order);

        // Ajouter les produits
        if (orderRequest.getItems() != null) {
            System.out.println("Adding " + orderRequest.getItems().size() + " items");

            for (OrderRequestDTO.OrderItemDTO itemDTO : orderRequest.getItems()) {
                System.out.println("Processing item: productId=" + itemDTO.getProductId() + ", quantity=" + itemDTO.getQuantity());

                Products product = productsRepository.findById(itemDTO.getProductId())
                        .orElseThrow(() -> {
                            System.out.println("Product not found with ID: " + itemDTO.getProductId());
                            return new RuntimeException("Produit non trouvé avec l'ID : " + itemDTO.getProductId());
                        });

                System.out.println("Product found: " + product.getId() + " - " + product.getName() + " - Price: " + product.getPrice());

                order.addProduct(product, itemDTO.getQuantity());
            }
        }

        // Sauvegarder la commande
        System.out.println("Saving order...");
        _Order savedOrder = orderRepository.save(order);
        System.out.println("Order saved with ID: " + savedOrder.getId());

        // Envoyer notification
        try {
            String orderNumber = generateOrderNumber(savedOrder.getId());
            notificationService.notifyOrderStatusChange(
                    client.getId(),
                    savedOrder.getId(),
                    "created",
                    orderNumber
            );
            System.out.println("Notification sent");
        } catch (Exception e) {
            System.err.println("Error sending notification: " + e.getMessage());

        }

        return savedOrder;
    }
    // Méthode pour générer un numéro de commande
    private String generateOrderNumber(Long orderId) {

        return "CMD-" + String.format("%06d", orderId);


    }
}