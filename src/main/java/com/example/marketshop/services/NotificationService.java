package com.example.marketshop.services;

import com.example.marketshop.models.*;
import com.example.marketshop.repositories.ClientRepository;
import com.example.marketshop.repositories.NotificationRepository;
import com.example.marketshop.repositories._OrderRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final UserService userService;
    private final ClientRepository clientRepository;
    private final _OrderRepository _orderRepository;

    private boolean isVendor(String role) {
        return "ROLE_VENDEUR".equals(role);
    }

    private boolean isAdmin(String role) {
        return "ROLE_ADMIN".equals(role);
    }

    @Transactional
    public Notification createAndSendNotification(Long userId, String title, String message,
                                                  String type, String link) {
        _User user = userService.getUserById(userId);

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setLink(link);
        notification.setStatus(NotificationStatus.UNREAD);

        Notification savedNotification = notificationRepository.save(notification);
        sendNotificationToUser(userId, savedNotification);
        return savedNotification;
    }

    @Transactional
    public Notification createOrderNotification(_User user, String orderNumber) {
        String fullName = user.getFullName();
        String title = "Nouvelle commande";
        String message = fullName + " a créé une commande #" + orderNumber;

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType("ORDER");
        notification.setRelatedOrderNumber(orderNumber);
        notification.setRelatedUserName(fullName);
        notification.setUserFullName(fullName);
        notification.setStatus(NotificationStatus.UNREAD);
        notification.setLink("/orders/" + orderNumber);

        Notification saved = notificationRepository.save(notification);
        sendToAllVendors(saved);
        return saved;
    }

    private void sendToAllVendors(Notification notification) {
        List<_User> vendors = userService.getUsersByRole(_Role.ROLE_VENDEUR);
        for (_User vendor : vendors) {
            String destination = "/user/" + vendor.getId() + "/queue/notifications";
            messagingTemplate.convertAndSend(destination, notification);
        }
    }

    public void notifyPaymentSuccess(Long userId, Long orderId, Double amount, String orderNumber) {
        _User user = userService.getUserById(userId);
        String title = "Paiement confirmé";
        String message = String.format("%s a effectué un paiement de %.2f€ pour la commande #%s",
                user.getFullName(), amount, orderNumber);
        String link = "/orders/" + orderId;

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType("PAYMENT");
        notification.setRelatedOrderNumber(orderNumber);
        notification.setRelatedUserName(user.getFullName());
        notification.setUserFullName(user.getFullName());
        notification.setStatus(NotificationStatus.UNREAD);
        notification.setLink(link);

        notificationRepository.save(notification);
    }

    public void notifyOrderStatusChange(Long clientId, Long orderId, String newStatus, String orderNumber) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new RuntimeException("Client non trouvé"));

        String title = "Statut de commande";
        String message = String.format("Votre commande #%s est maintenant '%s'.", orderNumber, newStatus);
        String link = "/orders/" + orderId;

        Notification notification = new Notification();
        notification.setUser(client);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType("ORDER");
        notification.setRelatedOrderNumber(orderNumber);
        notification.setRelatedUserName(client.getFullName());
        notification.setUserFullName(client.getFullName());
        notification.setStatus(NotificationStatus.UNREAD);
        notification.setLink(link);

        notificationRepository.save(notification);
        sendNotificationToUser(client.getId(), notification);
    }

    public List<Notification> getUserNotifications(Long userId, String role) {
        System.out.println("👤 Service: Récupération notifications pour:");
        System.out.println("   User ID: " + userId);
        System.out.println("   Rôle: " + role);

        if (isVendor(role) || isAdmin(role)) {
            System.out.println("📋 Vendeur/Admin - Récupère TOUTES les notifications");
            return notificationRepository.findAll();
        } else {
            System.out.println("📋 Utilisateur normal - Récupère ses notifications seulement");
            return notificationRepository.findByUserId(userId);
        }
    }

    public List<Notification> getUnreadNotifications(Long userId, String role) {
        if (isVendor(role) || isAdmin(role)) {
            return notificationRepository.findAll().stream()
                    .filter(n -> !n.isRead())
                    .collect(Collectors.toList());
        } else {
            return notificationRepository.findByUserIdAndIsReadFalse(userId);
        }
    }

    public Notification getNotificationById(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification non trouvée avec l'ID : " + id));
    }

    @Transactional
    public Notification markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification non trouvée"));

        notification.setRead(true);
        notification.setStatus(NotificationStatus.READ);
        return notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId, String role) {
        if (isVendor(role) || isAdmin(role)) {
            List<Notification> allNotifications = notificationRepository.findAll();
            allNotifications.forEach(n -> {
                n.setRead(true);
                n.setStatus(NotificationStatus.READ);
            });
            notificationRepository.saveAll(allNotifications);
            System.out.println("✅ Toutes les notifications marquées comme lues pour vendeur/admin");
        } else {
            notificationRepository.markAllAsRead(userId);
            System.out.println("✅ Notifications marquées comme lues pour utilisateur " + userId);
        }
    }

    public Long getUnreadCount(Long userId, String role) {
        if (isVendor(role) || isAdmin(role)) {
            return notificationRepository.findAll().stream()
                    .filter(n -> !n.isRead())
                    .count();
        } else {
            return notificationRepository.countUnreadByUserId(userId);
        }
    }

    private void sendNotificationToUser(Long userId, Notification notification) {
        String destination = "/user/" + userId + "/queue/notifications";
        messagingTemplate.convertAndSend(destination, notification);
        messagingTemplate.convertAndSend("/topic/notifications", notification);
    }

    @Transactional
    public void deleteNotification(Long notificationId) {
        notificationRepository.deleteById(notificationId);
    }

    @Transactional
    public void archiveOldNotifications() {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        notificationRepository.archiveOldNotifications(thirtyDaysAgo);
    }

    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }

    @PostConstruct
    public void createSampleNotifications() {
        try {
            if (notificationRepository.count() == 0) {
                System.out.println("🔧 Création de notifications d'exemple...");

                List<_User> users = userService.getUser();
                if (users.isEmpty()) {
                    System.out.println("⚠️  Aucun utilisateur trouvé pour créer des notifications");
                    return;
                }

                for (int i = 0; i < Math.min(users.size(), 5); i++) {
                    _User user = users.get(i);

                    // Notification de commande
                    Notification orderNotification = new Notification();
                    orderNotification.setUser(user);
                    orderNotification.setTitle("Nouvelle commande");
                    orderNotification.setMessage(user.getFullName() + " a créé une commande");
                    orderNotification.setType("ORDER");
                    orderNotification.setRelatedOrderNumber("CMD-" + (1000 + i));
                    orderNotification.setRelatedUserName(user.getFullName());
                    orderNotification.setUserFullName(user.getFullName());
                    orderNotification.setStatus(NotificationStatus.UNREAD);
                    orderNotification.setLink("/orders/CMD-" + (1000 + i));
                    orderNotification.setCreatedAt(LocalDateTime.now().minusHours(i * 2));
                    orderNotification.setRead(i % 2 == 0);

                    notificationRepository.save(orderNotification);

                    // Notification de paiement
                    Notification paymentNotification = new Notification();
                    paymentNotification.setUser(user);
                    paymentNotification.setTitle("Paiement confirmé");
                    paymentNotification.setMessage("Paiement confirmé pour la commande #CMD-" + (1000 + i));
                    paymentNotification.setType("PAYMENT");
                    paymentNotification.setRelatedOrderNumber("CMD-" + (1000 + i));
                    paymentNotification.setRelatedUserName(user.getFullName());
                    paymentNotification.setUserFullName(user.getFullName());
                    paymentNotification.setStatus(NotificationStatus.UNREAD);
                    paymentNotification.setLink("/payments/" + (2000 + i));
                    paymentNotification.setCreatedAt(LocalDateTime.now().minusHours(i * 2 + 1));
                    paymentNotification.setRead(i % 3 == 0);

                    notificationRepository.save(paymentNotification);
                }

                System.out.println("✅ " + notificationRepository.count() + " notifications d'exemple créées");
            }
        } catch (Exception e) {
            System.out.println("⚠️  Erreur lors de la création des notifications d'exemple: " + e.getMessage());
        }
    }
}