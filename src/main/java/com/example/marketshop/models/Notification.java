package com.example.marketshop.models;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private _User user;

    @Column(name = "user_id", insertable = false, updatable = false)
    private Long userId;

    @ManyToOne
    @JoinColumn(name = "client_id")
    private Client client;

    private String title;
    private String message;
    private String type; // ORDER, PAYMENT, PROMOTION, SYSTEM

    @Enumerated(EnumType.STRING)
    private NotificationStatus status;

    private boolean isRead = false;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;
    private String link;

    private String relatedOrderNumber;
    private String relatedUserName;
    private String userFullName;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = NotificationStatus.UNREAD;
        }
        if (user != null && userFullName == null) {
            userFullName = user.getFullName();
        }
    }

    public Long getUserId() {
        if (this.userId != null) {
            return this.userId;
        }
        if (user != null) {
            return user.getId();
        }
        return null;
    }

    public String getUserFullName() {
        if (userFullName != null) {
            return userFullName;
        }
        if (relatedUserName != null) {
            return relatedUserName;
        }
        if (user != null) {
            return user.getFullName();
        }
        return "Utilisateur";
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }
}