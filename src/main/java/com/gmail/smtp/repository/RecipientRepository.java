package com.gmail.smtp.repository;

import com.gmail.smtp.model.Recipient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RecipientRepository extends JpaRepository<Recipient, Long> {
    List<Recipient> findBySentFalse();
    Optional<Recipient> findByEmail(String email);
    void deleteAllBySentTrue();
    long countBySentTrue();
    long countBySentFalse();

    @Query("SELECT r.email FROM Recipient r")
    List<String> findAllEmails();

    boolean existsByEmail(String email);
}