package com.gmail.smtp.Scheduled;

import com.gmail.smtp.model.SMTPAccount;
import com.gmail.smtp.repository.SMTPAccountRepository;
import com.gmail.smtp.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Service
public class SMTPAccountScheduledService {

    private static final Logger logger = LoggerFactory.getLogger(SMTPAccountScheduledService.class);

    private final SMTPAccountRepository smtpAccountRepository;
    private final EmailService emailService;

    public SMTPAccountScheduledService(SMTPAccountRepository smtpAccountRepository, EmailService emailService) {
        this.smtpAccountRepository = smtpAccountRepository;
        this.emailService = emailService;
    }

    // This method will run every day at midnight (00:00)
    @Scheduled(cron = "0 0 0 * * *")
    public void resetSentCountAtMidnight() {
        smtpAccountRepository.resetSentCount(); // Call the custom method to reset sentCount
        logger.info("Sent count reset at midnight.");
    }

    /** Vérifie toutes les connexions SMTP chaque jour à 03 h 00. */
    @Scheduled(cron = "0 0 3 * * *")
    public void checkSMTPConnectionsScheduled() {

        Instant start = Instant.now();

        List<SMTPAccount> accounts = smtpAccountRepository.findAll();
        logger.info("🔍 Lancement de la vérification SMTP : {} compte(s) à tester", accounts.size());

        ExecutorService executor = Executors.newFixedThreadPool(
                Math.min(accounts.size(), 20));                  // pas plus de 20 threads

        List<Future<Boolean>> futures = new ArrayList<>();
        for (SMTPAccount smtp : accounts) {
            futures.add(executor.submit(() -> testAndDeactivateIfNeeded(smtp)));
        }

        executor.shutdown();

        int failed = 0;
        for (Future<Boolean> f : futures) {
            try {
                if (!f.get()) failed++;
            } catch (Exception e) {
                failed++;
                logger.error("❌ Erreur inattendue lors du test SMTP", e);
            }
        }

        Duration elapsed = Duration.between(start, Instant.now());

        if (failed == 0) {
            logger.info("✅ Toutes les connexions SMTP sont valides ({} ms)", elapsed.toMillis());
        } else {
            logger.warn("⚠️ {} compte(s) SMTP désactivé(s) – durée totale : {} ms",
                    failed, elapsed.toMillis());
        }
    }

    /** Teste la connexion pour un compte et le désactive si échec. */
    private boolean testAndDeactivateIfNeeded(SMTPAccount smtp) {
        boolean ok = emailService.testSMTPConnection(smtp);

        if (!ok && smtp.isActive()) {
            smtp.setActive(false);
            smtpAccountRepository.save(smtp);
            logger.debug("Compte {} désactivé (connexion échouée)", smtp.getUsername());
        } else if (logger.isDebugEnabled()) {
            logger.debug("Compte {} OK", smtp.getUsername());
        }
        return ok;
    }

}
