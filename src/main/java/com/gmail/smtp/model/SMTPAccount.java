package com.gmail.smtp.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
public class SMTPAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;
    private String password;
    private String host;
    private int port;
    private int sentCount = 0;
    private int delay = 2000; // un délai de 2 seconde entre les envois
    private int sendLimit = 1800; // Limite par défaut
    private boolean active = true;
    @Column(nullable = true) // Optional; this field may be null initially
    private LocalDateTime lastSentTime; // Field to store the last sent email time

    @Transient
    public boolean isLastSentMoreThanOneDayAgo() {
        if (lastSentTime == null) return false;
        return lastSentTime.isBefore(LocalDateTime.now().minusDays(1));
    }
}