package com.gmail.smtp.repository;

import com.gmail.smtp.model.SMTPAccount;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SMTPAccountRepository extends JpaRepository<SMTPAccount, Long> {
    List<SMTPAccount> findByActiveTrue();
    Optional<SMTPAccount> findByUsername(String username);

    @Modifying
    @Transactional
    @Query("UPDATE SMTPAccount s SET s.sentCount = 0")
    void resetSentCount();

    @Modifying
    @Transactional
    @Query("DELETE FROM SMTPAccount s WHERE s.active = false")
    int deleteByActiveFalse();

}