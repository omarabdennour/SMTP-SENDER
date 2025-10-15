package com.gmail.smtp.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
public class EmailAdresse {

    public EmailAdresse(String email, ListeDestinataires liste) {
        this.email = email;
        this.liste = liste;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    @ManyToOne
    @JoinColumn(name = "liste_id")
    private ListeDestinataires liste;
}
