package com.gmail.smtp.controller;

import com.gmail.smtp.model.Recipient;
import com.gmail.smtp.repository.RecipientRepository;
import com.gmail.smtp.repository.SMTPAccountRepository;
import com.gmail.smtp.util.EmailValidatorUtil;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;


@Controller
@RequestMapping("/recipients")
public class RecipientController {

    private final RecipientRepository recipientRepo;
    private final SMTPAccountRepository smtpRepo;

    public RecipientController(RecipientRepository recipientRepo, SMTPAccountRepository smtpRepo) {
        this.recipientRepo = recipientRepo;
        this.smtpRepo = smtpRepo;
    }

    @GetMapping("")
    public String listRecipients(@RequestParam(defaultValue = "0") int page, Model model) {
        Pageable pageable = PageRequest.of(page, 40); // 40 éléments par page
        Page<Recipient> pageRecipients = recipientRepo.findAll(pageable);

        model.addAttribute("page", pageRecipients);
        model.addAttribute("totalCount", recipientRepo.count());
        model.addAttribute("sentCount", recipientRepo.countBySentTrue());
        model.addAttribute("unsentCount", recipientRepo.countBySentFalse());

        return "recipients";
    }


    @PostMapping("/add-batch")
    public String addBatchRecipients(@RequestParam String rawData,
                                     RedirectAttributes ra) {

        int total = 0;
        int invalid = 0;
        int duplicatesInBatch = 0;
        int duplicatesInDb = 0;
        int added = 0;

        // Keep order of first appearance; automatically removes replicas
        Set<String> uniqueValidEmails = new java.util.LinkedHashSet<>();
        // Track duplicates found within this batch (for counting)
        Set<String> seen = new java.util.HashSet<>();
        // Collect a few invalid samples for feedback
        List<String> invalidSamples = new java.util.ArrayList<>(5);

        for (String line : rawData.split("\\r?\\n")) {
            String raw = (line == null) ? "" : line.trim();
            if (raw.isEmpty()) continue;

            total++;

            // Strip inline comments and "email:password" tails if present
            int hash = raw.indexOf('#');     if (hash >= 0) raw = raw.substring(0, hash).trim();
            int colon = raw.indexOf(':');    if (colon > 0) raw = raw.substring(0, colon).trim();

            // Normalize and validate
            String email = EmailValidatorUtil.normalize(raw);
            if (!EmailValidatorUtil.isValidEmail(email)) {
                invalid++;
                if (invalidSamples.size() < 5) invalidSamples.add(raw);
                continue;
            }

            // Count duplicates inside this batch; keep only the first occurrence
            if (!seen.add(email)) {
                duplicatesInBatch++;
                continue;
            }

            uniqueValidEmails.add(email);
        }

        // Persist only unique, valid emails that are not already in DB
        for (String email : uniqueValidEmails) {
            if (recipientRepo.existsByEmail(email)) {
                duplicatesInDb++;
                continue;
            }
            Recipient r = new Recipient();
            r.setEmail(email);
            r.setSent(false);
            recipientRepo.save(r);
            added++;
        }

        StringBuilder msg = new StringBuilder(String.format(
                "📩 %d ajoutés, 🔁 %d doublons (lot), 💽 %d déjà en base, 🛑 %d invalides, sur %d lignes.",
                added, duplicatesInBatch, duplicatesInDb, invalid, total
        ));
        if (!invalidSamples.isEmpty()) {
            msg.append(" Exemples invalides: ").append(String.join(", ", invalidSamples));
        }

        ra.addFlashAttribute("message", msg.toString());
        return "redirect:/recipients";
    }


    @GetMapping("/delete/{id}")
    public String deleteRecipient(@PathVariable Long id) {
        recipientRepo.deleteById(id);
        return "redirect:/recipients";
    }

    @Transactional
    @PostMapping("/delete-sent")
    public String deleteSentRecipients() {
        recipientRepo.deleteAllBySentTrue();
        return "redirect:/recipients";
    }

    @PostMapping("/delete-all")
    public String deleteAllRecipients(RedirectAttributes redirectAttributes) {
        recipientRepo.deleteAll();
        redirectAttributes.addFlashAttribute("message", "🗑️ Tous les destinataires ont été supprimés.");
        return "redirect:/recipients";
    }

}
