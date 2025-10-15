package com.gmail.smtp.controller;

import com.gmail.smtp.model.EmailAdresse;
import com.gmail.smtp.model.ListeDestinataires;
import com.gmail.smtp.repository.EmailAdresseRepository;
import com.gmail.smtp.repository.ListeDestinatairesRepository;
import com.gmail.smtp.service.RecipientService;
import com.gmail.smtp.util.EmailValidatorUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Controller
@RequestMapping("mes-listes")
public class MesListesController {

    private final ListeDestinatairesRepository listeRepo;
    private final EmailAdresseRepository emailRepo;
    private final RecipientService recipientService;

    public MesListesController(ListeDestinatairesRepository listeRepo, EmailAdresseRepository emailRepo, RecipientService recipientService) {
        this.listeRepo = listeRepo;
        this.emailRepo = emailRepo;
        this.recipientService = recipientService;
    }

    @GetMapping("")
    public String afficherMesListes(Model model) {
        List<ListeDestinataires> listes = listeRepo.findAll();
        model.addAttribute("listes", listes);

        // Map des ID -> nombre d'emails par liste
        Map<Long, Long> emailsCount = listes.stream()
                .collect(Collectors.toMap(
                        ListeDestinataires::getId,
                        liste -> emailRepo.countByListeId(liste.getId())
                ));

        model.addAttribute("emailsCount", emailsCount);
        model.addAttribute("nouvelleListe", new ListeDestinataires());
        return "mes-listes";
    }

    @PostMapping("")
    public String ajouterListe(@ModelAttribute ListeDestinataires nouvelleListe) {
        if (nouvelleListe.getNom() != null && !nouvelleListe.getNom().trim().isEmpty()) {
            listeRepo.save(new ListeDestinataires(nouvelleListe.getNom()));
        }
        return "redirect:/mes-listes";
    }

    @PostMapping("/upload/{id}")
    public String importEmails(@PathVariable Long id,
                               @RequestParam("file") MultipartFile file,
                               RedirectAttributes redirectAttributes) {

        Logger logger = LoggerFactory.getLogger(getClass());

        var list = listeRepo.findById(id).orElse(null);
        if (list == null || file.isEmpty()) {
            logger.warn("Import failed: list not found or file is empty (id = {})", id);
            redirectAttributes.addFlashAttribute("message",
                    "⚠️ Import failed: list not found or file is empty.");
            return "redirect:/mes-listes";
        }

        AtomicInteger totalRead = new AtomicInteger();
        int totalValid = 0;
        int totalIgnored = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            Set<String> uniqueEmails = reader.lines()
                    .map(EmailValidatorUtil::normalize)
                    .peek(line -> {
                        if (line != null && !line.isEmpty()) totalRead.getAndIncrement();
                    })
                    .filter(EmailValidatorUtil::isValidEmail)
                    .collect(Collectors.toSet());

            totalValid = uniqueEmails.size();
            totalIgnored = totalRead.get() - totalValid;

            for (String email : uniqueEmails) {
                emailRepo.save(new EmailAdresse(email, list));
            }

            logger.info("✅ Import completed: {} valid, {} ignored, for list '{}'",
                    totalValid, totalIgnored, list.getNom());

            redirectAttributes.addFlashAttribute("message",
                    "✅ " + totalValid + " valid emails imported. " + totalIgnored + " ignored.");

        } catch (Exception e) {
            logger.error("❌ Error during email import for list '{}'", list.getNom(), e);
            redirectAttributes.addFlashAttribute("message",
                    "❌ An error occurred during import. Please try again.");
        }

        return "redirect:/mes-listes";
    }


    @PostMapping("/delete/{id}")
    public String supprimerListe(@PathVariable Long id) {
        // Étape 1 : suppression explicite des emails (sécurité maximale)
        emailRepo.deleteAllByListeId(id);

        // Étape 2 : suppression de la liste elle-même
        if (listeRepo.existsById(id)) {
            listeRepo.deleteById(id);
        }
        return "redirect:/mes-listes";
    }

    @PostMapping("/copy-to-recipients/{id}")
    public String copyToRecipients(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        int count = recipientService.copyEmailsToRecipients(id);
        redirectAttributes.addFlashAttribute("message",
                count + " email(s) ajoutés à la liste d’envoi.");
        return "redirect:/mes-listes";
    }


}