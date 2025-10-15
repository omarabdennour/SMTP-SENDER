package com.gmail.smtp.repository;

import com.gmail.smtp.model.EmailAdresse;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface EmailAdresseRepository extends JpaRepository<EmailAdresse, Long> {
    long countByListeId(Long listeId);

    @Modifying
    @Transactional
    @Query("DELETE FROM EmailAdresse e WHERE e.liste.id = :listeId")
    void deleteAllByListeId(Long listeId);
}