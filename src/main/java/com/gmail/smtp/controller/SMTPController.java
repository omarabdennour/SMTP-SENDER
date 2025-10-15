package com.gmail.smtp.controller;

import com.gmail.smtp.model.SMTPAccount;
import com.gmail.smtp.repository.SMTPAccountRepository;
import com.gmail.smtp.service.EmailService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Controller
@RequestMapping("/smtp")
public class SMTPController {

    @Autowired
    private SMTPAccountRepository smtpAccountRepository;
    @Autowired
    private EmailService emailService;

    @GetMapping
    public String viewSmtpPage(Model model) {
        List<SMTPAccount> smtpAccounts = smtpAccountRepository.findAll();

        long totalCount = smtpAccounts.size();
        long activeCount = smtpAccounts.stream().filter(SMTPAccount::isActive).count();
        long inactiveCount = totalCount - activeCount;

        model.addAttribute("smtpTotalCount", totalCount);
        model.addAttribute("smtpActiveCount", activeCount);
        model.addAttribute("smtpInactiveCount", inactiveCount);
        model.addAttribute("smtpAccounts", smtpAccounts); // ✅ Ajout essentiel

        return "smtp";
    }

    @PostMapping("/add-batch")
    public String addSmtpBatch(@RequestParam("rawData") String rawData, RedirectAttributes redirectAttributes) {
        String[] lines = rawData.split("\\r?\\n");
        int added = 0, duplicates = 0;

        for (String line : lines) {
            String[] parts = line.trim().split(":", 2);
            if (parts.length != 2) continue;

            String email = parts[0].trim();
            String password = parts[1].trim();

            // Vérifie si déjà existant
            if (smtpAccountRepository.findByUsername(email).isPresent()) {
                duplicates++;
                continue;
            }

            SMTPAccount smtp = new SMTPAccount();
            smtp.setUsername(email);
            smtp.setPassword(password);
            smtp.setHost("smtp.gmail.com");
            smtp.setPort(587);
            smtp.setSentCount(0);
            smtp.setActive(true);

            smtpAccountRepository.save(smtp);
            added++;
        }

        String message = "✅ " + added + " compte(s) ajouté(s).";
        if (duplicates > 0) {
            message += " ⚠️ " + duplicates + " doublon(s) ignoré(s).";
        }

        redirectAttributes.addFlashAttribute("message", message);
        return "redirect:/smtp";
    }

    @PostMapping("/add")
    public String addSmtpAccount(@ModelAttribute("newSmtpAccount") SMTPAccount smtpAccount) {
        smtpAccountRepository.save(smtpAccount);
        return "redirect:/smtp";
    }



    @GetMapping("/toggle/{id}")
    public String toggleSmtpStatus(@PathVariable Long id) {
        smtpAccountRepository.findById(id).ifPresent(account -> {
            account.setActive(!account.isActive());
            smtpAccountRepository.save(account);
        });
        return "redirect:/smtp";
    }

    @GetMapping("/check-connections")
    public String checkSMTPConnections(RedirectAttributes redirectAttributes) {
        List<SMTPAccount> accounts = smtpAccountRepository.findAll();
        ExecutorService executor = Executors.newFixedThreadPool(20); // Ajuste le nombre de threads selon ton CPU
        List<Future<Boolean>> futures = new ArrayList<>();

        for (SMTPAccount smtp : accounts) {
            futures.add(executor.submit(() -> {
                boolean isOk = emailService.testSMTPConnection(smtp);
                if (!isOk && smtp.isActive()) {
                    smtp.setActive(false);
                    smtpAccountRepository.save(smtp);
                    return false;
                }
                return true;
            }));
        }

        executor.shutdown();

        int failed = 0;
        for (Future<Boolean> f : futures) {
            try {
                if (!f.get()) failed++;
            } catch (Exception e) {
                failed++;
            }
        }

        redirectAttributes.addFlashAttribute("message",
                failed == 0
                        ? "✅ Toutes les connexions SMTP sont valides."
                        : "⚠️ " + failed + " compte(s) SMTP désactivé(s) (connexion échouée).");

        return "redirect:/smtp";
    }

    @PostMapping("/test/{id}")
    public String testSingleSMTP(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        smtpAccountRepository.findById(id).ifPresent(account -> {
            String result = emailService.testSMTPConnectionWithError(account);
            if ("OK".equals(result)) {
                redirectAttributes.addFlashAttribute("message", "✅ Connexion réussie pour " + account.getUsername());
            } else {
                redirectAttributes.addFlashAttribute("message", "❌ Erreur pour " + account.getUsername() + " : " + result);
            }
        });
        return "redirect:/smtp";
    }

    @PostMapping("/send-email/{id}")
    public String sendTestEmail(@PathVariable Long id,
                                @RequestParam("to") String to,
                                RedirectAttributes redirectAttributes) {
        smtpAccountRepository.findById(id).ifPresent(account -> {
            try {
                emailService.sendTestEmail(account, to);
                redirectAttributes.addFlashAttribute("message",
                        "📧 E-mail envoyé avec succès depuis " + account.getUsername() + " à " + to);
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("message",
                        "❌ Échec d'envoi : " + e.getMessage());
            }
        });
        return "redirect:/smtp";
    }



    @GetMapping("/delete/{id}")
    public String deleteSmtpAccount(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        smtpAccountRepository.findById(id).ifPresent(account -> {
            smtpAccountRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "🗑️ Compte supprimé : " + account.getUsername());
        });
        return "redirect:/smtp";
    }


    @GetMapping("/reset-count/{id}")
    public String resetSentCount(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        smtpAccountRepository.findById(id).ifPresent(account -> {
            account.setSentCount(0);
            smtpAccountRepository.save(account);
        });
        redirectAttributes.addFlashAttribute("message", "🔄 Compteur réinitialisé.");
        return "redirect:/smtp";
    }

    @PostMapping("/update-limit/{id}")
    public String updateSendLimit(@PathVariable Long id, @RequestParam("limit") int limit, RedirectAttributes redirectAttributes) {
        smtpAccountRepository.findById(id).ifPresent(account -> {
            account.setSendLimit(limit);
            smtpAccountRepository.save(account);
        });
        redirectAttributes.addFlashAttribute("message", "✅ Limite mise à jour.");
        return "redirect:/smtp";
    }

    @PostMapping("/reset-count/all")
    public String resetAllCounters(RedirectAttributes redirectAttributes) {
        List<SMTPAccount> accounts = smtpAccountRepository.findAll();
        for (SMTPAccount account : accounts) {
            account.setSentCount(0);
        }
        smtpAccountRepository.saveAll(accounts);
        redirectAttributes.addFlashAttribute("message", "🔁 Tous les compteurs ont été réinitialisés.");
        return "redirect:/smtp";
    }

    @PostMapping("/update-limit/all")
    public String updateLimitForAll(@RequestParam("limit") int limit, RedirectAttributes redirectAttributes) {
        List<SMTPAccount> accounts = smtpAccountRepository.findAll();
        for (SMTPAccount account : accounts) {
            account.setSendLimit(limit);
        }
        smtpAccountRepository.saveAll(accounts);
        redirectAttributes.addFlashAttribute("message", "📈 Limite mise à jour pour tous les comptes.");
        return "redirect:/smtp";
    }

    @PostMapping("/update-delay/all")
    public String updateDelayForAll(@RequestParam("delay") int delay, RedirectAttributes redirectAttributes) {
        List<SMTPAccount> accounts = smtpAccountRepository.findAll();
        for (SMTPAccount account : accounts) {
            account.setDelay(delay);
        }
        smtpAccountRepository.saveAll(accounts);
        redirectAttributes.addFlashAttribute("message", "\uD83D\uDD27 délai mise à jour pour tous les comptes.");
        return "redirect:/smtp";
    }

    @PostMapping("/activate/all")
    public String activateAllSMTPAccounts(RedirectAttributes redirectAttributes) {
        List<SMTPAccount> accounts = smtpAccountRepository.findAll();
        for (SMTPAccount account : accounts) {
            account.setActive(true);
        }
        smtpAccountRepository.saveAll(accounts);
        redirectAttributes.addFlashAttribute("message", "✔️ Tous les comptes SMTP ont été activés.");
        return "redirect:/smtp";
    }
    @PostMapping("/delete-inactive")
    public String deleteInactiveAccounts(RedirectAttributes redirectAttributes) {
        int deletedCount = smtpAccountRepository.deleteByActiveFalse();
        redirectAttributes.addFlashAttribute("message", deletedCount + " compte(s) SMTP inactif(s) supprimé(s).");
        return "redirect:/smtp";
    }

    @GetMapping("/download-active")
    public void downloadActiveSMTPAccounts(HttpServletResponse response) throws Exception {
        List<SMTPAccount> activeAccounts = smtpAccountRepository.findByActiveTrue();

        // Configuration de la réponse HTTP
        response.setContentType("text/plain");
        response.setHeader("Content-Disposition", "attachment; filename=smtp_active.txt");

        try (PrintWriter writer = response.getWriter()) {
            for (SMTPAccount account : activeAccounts) {
                writer.println(account.getUsername() + ":" + account.getPassword());
            }
        }
    }
}
