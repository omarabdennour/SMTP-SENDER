package com.gmail.smtp.repository;

import com.gmail.smtp.model.ListeDestinataires;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ListeDestinatairesRepository extends JpaRepository<ListeDestinataires, Long> {
    // Pas besoin d'ajouter de méthode pour l'instant
}