package com.gmail.smtp.controller;

import com.gmail.smtp.model.EmailCampaign;
import com.gmail.smtp.repository.EmailCampaignRepository;
import com.gmail.smtp.service.CampaignExecutionService;
import com.gmail.smtp.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/campaigns")
public class EmailCampaignController {

    @Autowired
    private EmailCampaignRepository emailCampaignRepository;

    @Autowired
    private CampaignExecutionService campaignExecutionService;

    @Autowired
    private EmailService emailService;

    // 📋 Affiche la liste des campagnes
    @GetMapping
    public String listCampaigns(Model model) {
        List<EmailCampaign> campaigns = emailCampaignRepository.findAll();
        Map<Long, Boolean> runningMap = new HashMap<>();
        for (EmailCampaign c : campaigns) {
            runningMap.put(c.getId(), campaignExecutionService.isRunning(c.getId()));
        }

        model.addAttribute("campaigns", campaigns);
        model.addAttribute("runningMap", runningMap);
        return "campaigns";
    }

    // ➕ Affiche le formulaire de création
    @GetMapping("/new")
    public String newCampaignForm(Model model) {
        model.addAttribute("campaign", new EmailCampaign());
        return "campaign-form";
    }

    // ✏️ Affiche le formulaire d'édition
    @GetMapping("/edit/{id}")
    public String editCampaignForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        return emailCampaignRepository.findById(id).map(campaign -> {
            model.addAttribute("campaign", campaign);
            return "campaign-form";
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("message", "❌ Campagne introuvable.");
            return "redirect:/campaigns";
        });
    }

    @PostMapping("/save")
    public String handleCampaignAction(
            @ModelAttribute EmailCampaign campaign,
            @RequestParam(required = false) String email,
            @RequestParam String actionType,
            RedirectAttributes redirectAttributes
    ) {
        EmailCampaign saved = emailCampaignRepository.save(campaign);

        if ("test".equals(actionType)) {
            // Sauvegarder + tester
            if (email == null || email.isBlank()) {
                redirectAttributes.addFlashAttribute("message", "❌ Email de test requis.");
                return "redirect:/campaigns/edit/" + saved.getId();
            }

            boolean sent = emailService.sendEmailToSingleRecipient(
                    email,
                    saved.getSubject(),
                    saved.getHtmlBody(),
                    saved.getSenderName()
            );

            String resultMsg = sent
                    ? "✅ Campagne sauvegardée et email de test envoyé à " + email
                    : "❌ Envoi du test échoué. Vérifiez SMTP.";
            redirectAttributes.addFlashAttribute("message", resultMsg);

            return "redirect:/campaigns/edit/" + saved.getId();
        }

        // Sinon : simple sauvegarde
        redirectAttributes.addFlashAttribute("message", "✅ Campagne sauvegardée !");
        return "redirect:/campaigns";
    }

    // 🗑️ Suppression
    @GetMapping("/delete/{id}")
    public String deleteCampaign(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (emailCampaignRepository.existsById(id)) {
            emailCampaignRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("message", "🗑️ Campagne supprimée.");
        } else {
            redirectAttributes.addFlashAttribute("message", "❌ Campagne non trouvée.");
        }
        return "redirect:/campaigns";
    }

    // ▶️ Lancer une campagne
    @GetMapping("/start/{id}")
    public String startCampaign(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return emailCampaignRepository.findById(id).map(campaign -> {
            if (campaignExecutionService.isRunning(id)) {
                redirectAttributes.addFlashAttribute("message", "🚫 Campagne déjà en cours.");
            } else {
                Runnable task = () -> {
                    emailService.sendCampaign(id, campaign.getSubject(), campaign.getHtmlBody(), campaign.getSenderName());
                    campaign.setSent(true);
                    emailCampaignRepository.save(campaign);
                };
                campaignExecutionService.startCampaign(id, task);
                redirectAttributes.addFlashAttribute("message", "✅ Campagne lancée.");
            }
            return "redirect:/campaigns";
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("message", "❌ Campagne introuvable.");
            return "redirect:/campaigns";
        });
    }

    // ⏹️ Arrêter une campagne
    @GetMapping("/stop/{id}")
    public String stopCampaign(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        if (campaignExecutionService.isRunning(id)) {
            campaignExecutionService.stopCampaign(id);
            redirectAttributes.addFlashAttribute("message", "⛔ Campagne arrêtée.");
        } else {
            redirectAttributes.addFlashAttribute("message", "ℹ️ Aucune campagne en cours à arrêter.");
        }
        return "redirect:/campaigns";
    }



}
