package com.example.marketshop.repositories;

import com.example.marketshop.models.Notification;
import com.example.marketshop.models.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Méthode 1: Pour les utilisateurs normaux (seulement leurs notifications)
    List<Notification> findByUserId(Long userId);

    // Méthode 2: Pour les notifications non lues
    List<Notification> findByUserIdAndIsReadFalse(Long userId);

    // Méthode 3: Via requête JPQL
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId")
    List<Notification> findByUser_Id(@Param("userId") Long userId);

    // Pour client
    @Query("SELECT n FROM Notification n WHERE n.client.id = :clientId")
    List<Notification> findByClientId(@Param("clientId") Long clientId);

    // Ou avec requête JPQL pour non lues
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId AND n.isRead = false")
    List<Notification> findByUser_IdAndIsReadFalse(@Param("userId") Long userId);

    // Avec statut
    List<Notification> findByUserIdAndStatus(Long userId, NotificationStatus status);

    // Ou avec requête JPQL
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId AND n.status = :status")
    List<Notification> findByUser_IdAndStatus(@Param("userId") Long userId, @Param("status") NotificationStatus status);

    // Compte des non lues
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.user.id = :userId AND n.isRead = false")
    Long countUnreadByUserId(@Param("userId") Long userId);

    // Marquer toutes comme lues
    @Transactional
    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.user.id = :userId AND n.isRead = false")
    void markAllAsRead(@Param("userId") Long userId);

    // Archiver anciennes notifications
    @Transactional
    @Modifying
    @Query("UPDATE Notification n SET n.status = 'ARCHIVED' WHERE n.createdAt < :date")
    void archiveOldNotifications(@Param("date") java.time.LocalDateTime date);
}