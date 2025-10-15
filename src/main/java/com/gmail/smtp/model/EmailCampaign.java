package com.gmail.smtp.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Data
public class EmailCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String subject;
    @Lob
    private String htmlBody;
    private String senderName;
    @UpdateTimestamp
    private LocalDateTime createdAt;
    private boolean sent = false;
}