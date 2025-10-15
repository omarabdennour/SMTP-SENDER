package com.gmail.smtp.service;

import com.gmail.smtp.model.EmailAdresse;
import com.gmail.smtp.model.ListeDestinataires;
import com.gmail.smtp.model.Recipient;
import com.gmail.smtp.repository.ListeDestinatairesRepository;
import com.gmail.smtp.repository.RecipientRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecipientService {
    private final RecipientRepository recipientRepository;
    private final ListeDestinatairesRepository listeRepository;


    @Transactional
    public int copyEmailsToRecipients(Long listeId) {
        ListeDestinataires liste = listeRepository.findById(listeId)
                .orElseThrow(() -> new IllegalArgumentException("Liste non trouvée"));

        List<String> existingEmails = recipientRepository.findAllEmails();

        List<Recipient> newRecipients = liste.getEmailAdresses().stream()
                .map(EmailAdresse::getEmail)
                .filter(email -> !existingEmails.contains(email)) // avoid duplicates
                .map(email -> {
                    Recipient r = new Recipient();
                    r.setEmail(email);
                    r.setSent(false);
                    return r;
                })
                .collect(Collectors.toList());

        recipientRepository.saveAll(newRecipients);

        return newRecipients.size();
    }

}
