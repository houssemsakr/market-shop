package com.example.marketshop.controllers;

import com.example.marketshop.models.Notification;
import com.example.marketshop.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    private Map<String, Object> getUserInfoFromAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        Map<String, Object> userInfo = new HashMap<>();

        System.out.println("🔍 DEBUG Authentication:");
        System.out.println("   Name: " + authentication.getName());
        System.out.println("   Principal: " + authentication.getPrincipal());

        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new RuntimeException("Utilisateur non authentifié");
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof org.springframework.security.oauth2.jwt.Jwt) {
            org.springframework.security.oauth2.jwt.Jwt jwt = (org.springframework.security.oauth2.jwt.Jwt) principal;

            Long userId = jwt.getClaim("userId");
            if (userId == null) {
                userId = jwt.getClaim("id");
            }
            if (userId == null) {
                Object userIdObj = jwt.getClaim("userId");
                if (userIdObj instanceof String) {
                    try {
                        userId = Long.parseLong((String) userIdObj);
                    } catch (NumberFormatException e) {
                        // Ignorer
                    }
                }
            }

            String role = jwt.getClaim("role");
            if (role == null) {
                String scope = jwt.getClaim("scope");
                if (scope != null && scope.contains("ROLE_")) {
                    role = scope;
                }
            }

            userInfo.put("userId", userId != null ? userId : 1L);
            userInfo.put("role", role != null ? role : "ROLE_USER");

            System.out.println("✅ User info extrait:");
            System.out.println("   ID: " + userInfo.get("userId"));
            System.out.println("   Rôle: " + userInfo.get("role"));
        } else {
            System.out.println("⚠️  Principal n'est pas un JWT, type: " + principal.getClass().getName());
            userInfo.put("userId", 1L);
            userInfo.put("role", "ROLE_ADMIN");
        }

        return userInfo;
    }

    @GetMapping
    public ResponseEntity<List<Notification>> getUserNotifications() {
        Map<String, Object> userInfo = getUserInfoFromAuthentication();
        Long userId = (Long) userInfo.get("userId");
        String role = (String) userInfo.get("role");

        System.out.println("📡 GET /api/notifications appelé");
        System.out.println("   Pour userId: " + userId);
        System.out.println("   Avec rôle: " + role);

        List<Notification> notifications = notificationService.getUserNotifications(userId, role);
        System.out.println("📊 " + notifications.size() + " notifications retournées");

        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/unread")
    public ResponseEntity<List<Notification>> getUnreadNotifications() {
        Map<String, Object> userInfo = getUserInfoFromAuthentication();
        Long userId = (Long) userInfo.get("userId");
        String role = (String) userInfo.get("role");

        List<Notification> notifications = notificationService.getUnreadNotifications(userId, role);
        System.out.println("📊 " + notifications.size() + " notifications non lues pour " + role);

        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/unread/count")
    public ResponseEntity<Map<String, Long>> getUnreadCount() {
        Map<String, Object> userInfo = getUserInfoFromAuthentication();
        Long userId = (Long) userInfo.get("userId");
        String role = (String) userInfo.get("role");

        Long count = notificationService.getUnreadCount(userId, role);
        System.out.println("🔢 " + count + " notifications non lues pour " + role);

        return ResponseEntity.ok(Map.of("count", count));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Notification> markAsRead(@PathVariable Long id) {
        Map<String, Object> userInfo = getUserInfoFromAuthentication();
        Long userId = (Long) userInfo.get("userId");
        String role = (String) userInfo.get("role");

        Notification notification = notificationService.getNotificationById(id);

        boolean isVendor = "ROLE_VENDEUR".equals(role);
        boolean isAdmin = "ROLE_ADMIN".equals(role);

        if (!isVendor && !isAdmin && !userId.equals(notification.getUserId())) {
            System.out.println("⛔ Accès refusé: notification n'appartient pas à l'utilisateur");
            return ResponseEntity.status(403).build();
        }

        Notification updated = notificationService.markAsRead(id);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead() {
        Map<String, Object> userInfo = getUserInfoFromAuthentication();
        Long userId = (Long) userInfo.get("userId");
        String role = (String) userInfo.get("role");

        System.out.println("📝 Marquer toutes comme lues pour " + role + " (userId: " + userId + ")");
        notificationService.markAllAsRead(userId, role);

        return ResponseEntity.ok().build();
    }

    @GetMapping("/all")
    public ResponseEntity<List<Notification>> getAllNotifications() {
        System.out.println("🐛 DEBUG: Récupération de TOUTES les notifications");
        List<Notification> allNotifications = notificationService.getAllNotifications();
        System.out.println("📊 Total en base: " + allNotifications.size());

        allNotifications.forEach(n -> {
            System.out.println("   ID: " + n.getId() +
                    ", User: " + n.getUserFullName() +
                    ", Order: " + n.getRelatedOrderNumber() +
                    ", Title: " + n.getTitle() +
                    ", IsRead: " + n.isRead());
        });

        return ResponseEntity.ok(allNotifications);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotification(@PathVariable Long id) {
        Map<String, Object> userInfo = getUserInfoFromAuthentication();
        Long userId = (Long) userInfo.get("userId");
        String role = (String) userInfo.get("role");

        Notification notification = notificationService.getNotificationById(id);

        boolean isVendor = "ROLE_VENDEUR".equals(role);
        boolean isAdmin = "ROLE_ADMIN".equals(role);

        if (!isVendor && !isAdmin && !userId.equals(notification.getUserId())) {
            System.out.println("⛔ Accès refusé pour suppression: notification n'appartient pas à l'utilisateur");
            return ResponseEntity.status(403).build();
        }

        notificationService.deleteNotification(id);
        System.out.println("🗑️  Notification " + id + " supprimée par " + role + " (userId: " + userId + ")");

        return ResponseEntity.ok().build();
    }

    @MessageMapping("/send-notification")
    @SendTo("/topic/notifications")
    public Notification sendNotification(Notification notification) {
        return notification;
    }

    @MessageMapping("/private-notification")
    @SendToUser("/queue/notifications")
    public Notification sendPrivateNotification(Notification notification) {
        return notification;
    }

    @GetMapping("/test-auth")
    public ResponseEntity<Map<String, Object>> testAuth() {
        Map<String, Object> userInfo = getUserInfoFromAuthentication();

        Map<String, Object> response = new HashMap<>();
        response.put("userInfo", userInfo);
        response.put("timestamp", System.currentTimeMillis());
        response.put("message", "Test d'authentification réussi");

        return ResponseEntity.ok(response);
    }
}