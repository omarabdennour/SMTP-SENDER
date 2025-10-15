package com.gmail.smtp.service;

import com.gmail.smtp.model.Recipient;
import com.gmail.smtp.model.SMTPAccount;
import com.gmail.smtp.repository.RecipientRepository;
import com.gmail.smtp.repository.SMTPAccountRepository;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class EmailService {

    private final SMTPAccountRepository smtpRepo;
    private final RecipientRepository recipientRepo;

    public EmailService(SMTPAccountRepository smtpRepo, RecipientRepository recipientRepo) {
        this.smtpRepo = smtpRepo;
        this.recipientRepo = recipientRepo;
    }

    public void sendCampaign(Long campaignId, String subject, String htmlBody, String fromName) {
        Queue<Recipient> recipientQueue = new ConcurrentLinkedQueue<>(recipientRepo.findBySentFalse());
        List<SMTPAccount> smtpAccounts = smtpRepo.findByActiveTrue().stream()
                .filter(acc -> acc.getSendLimit() == 0 || acc.getSentCount() < acc.getSendLimit())
                .toList();

        int totalSmtp = smtpAccounts.size();
        if (totalSmtp == 0) {
            System.out.println("⚠️ Aucun compte SMTP disponible sous la limite !");
            return;
        }

        ExecutorService smtpExecutor = Executors.newFixedThreadPool(totalSmtp);

        for (SMTPAccount smtp : smtpAccounts) {
            smtpExecutor.submit(() -> {
                while (!recipientQueue.isEmpty()) {
                    if (Thread.currentThread().isInterrupted()) {
                        System.out.println("🔁 SMTP thread interrompu pour " + smtp.getUsername());
                        return;
                    }

                    if (smtp.getSendLimit() > 0 && smtp.getSentCount() >= smtp.getSendLimit()) {
                        System.out.println("⛔️ Limite atteinte pour " + smtp.getUsername());
                        return;
                    }

                    Recipient recipient = recipientQueue.poll();
                    if (recipient == null) break;

                    try {
                        boolean sent = sendEmail(smtp, recipient.getEmail(), subject, htmlBody, fromName);
                        if (sent) {
                            recipient.setSent(true);

                            synchronized (smtp) {
                                smtp.setSentCount(smtp.getSentCount() + 1);
                                // Update the lastSentTime after sending the email
                                smtp.setLastSentTime(LocalDateTime.now());
                                smtpRepo.save(smtp);
                            }
                            recipientRepo.save(recipient);
                        }

                        if (smtp.getSendLimit() > 0 && smtp.getSentCount() >= smtp.getSendLimit()) {
                            System.out.println("✅ Limite atteinte après envoi pour " + smtp.getUsername());
                            return;
                        }

                        Thread.sleep(smtp.getDelay());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    } catch (Exception e) {
                        System.out.println("❗ Erreur SMTP " + smtp.getUsername() + " : " + e.getMessage());
                    }
                }
            });
        }

        smtpExecutor.shutdown();
        try {
            if (!smtpExecutor.awaitTermination(60, TimeUnit.MINUTES)) {
                smtpExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            smtpExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public boolean sendEmail(SMTPAccount smtp, String to, String subject, String htmlBody, String fromName) {
        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.host", smtp.getHost());
            props.put("mail.smtp.port", String.valueOf(smtp.getPort()));

            Session session = Session.getInstance(props, new Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(smtp.getUsername(), smtp.getPassword());
                }
            });

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(smtp.getUsername(), fromName));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject);
            message.setContent(htmlBody, "text/html; charset=utf-8");

            Transport.send(message);
            return true;
        } catch (Exception e) {
            System.err.println("❌ Failed to send email to " + to + " via " + smtp.getUsername() + ": " + e.getMessage());
            return false;
        }
    }

    public boolean testSMTPConnection(SMTPAccount smtp) {
        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.host", smtp.getHost());
            props.put("mail.smtp.port", String.valueOf(smtp.getPort()));

            Session session = Session.getInstance(props, new Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(smtp.getUsername(), smtp.getPassword());
                }
            });

            Transport transport = session.getTransport("smtp");
            transport.connect();
            transport.close();
            return true;

        } catch (Exception e) {
            System.err.println("❌ Connexion SMTP échouée pour " + smtp.getUsername() + ": " + e.getMessage());
            return false;
        }
    }

    public String testSMTPConnectionWithError(SMTPAccount account) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", account.getHost());
        props.put("mail.smtp.port", String.valueOf(account.getPort()));
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");

        Session session = Session.getInstance(props);
        try (Transport transport = session.getTransport("smtp")) {
            transport.connect(account.getHost(), account.getPort(), account.getUsername(), account.getPassword());
            return "OK";
        } catch (MessagingException e) {
            return e.getMessage(); // ou e.toString() pour plus de détails
        } catch (Exception e) {
            return "Erreur inattendue : " + e.getMessage();
        }
    }

    public boolean sendEmailToSingleRecipient(String email, String subject, String htmlBody, String fromName) {
        List<SMTPAccount> smtpAccounts = smtpRepo.findByActiveTrue();
        if (smtpAccounts.isEmpty()) return false;

        SMTPAccount smtp = smtpAccounts.get(0); // Utilise le premier compte actif disponible
        return sendEmail(smtp, email, subject, htmlBody, fromName);
    }


    public void sendTestEmail(SMTPAccount account, String to) throws MessagingException {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", account.getHost());
        props.put("mail.smtp.port", String.valueOf(account.getPort()));

        Session session = Session.getInstance(props, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(account.getUsername(), account.getPassword());
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(account.getUsername()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to)); // Changez l'adresse ici
        message.setSubject("Test SMTP depuis " + account.getUsername());
        message.setText("Ceci est un e-mail de test envoyé par votre application SMTP.");

        Transport.send(message);
    }

}
