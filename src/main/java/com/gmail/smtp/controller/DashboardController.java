package com.gmail.smtp.controller;

import com.gmail.smtp.model.Recipient;
import com.gmail.smtp.model.SMTPAccount;
import com.gmail.smtp.repository.RecipientRepository;
import com.gmail.smtp.repository.SMTPAccountRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping({"/Dashboard","/"})
public class DashboardController {

    private final SMTPAccountRepository smtpRepo;
    private final RecipientRepository recipientRepo;

    public DashboardController(SMTPAccountRepository smtpRepo, RecipientRepository recipientRepo) {
        this.smtpRepo = smtpRepo;
        this.recipientRepo = recipientRepo;
    }

    @GetMapping
    public String showDashboard(Model model) {
        List<SMTPAccount> smtpAccounts = smtpRepo.findAll();
        List<Recipient> recipients = recipientRepo.findAll();

        long smtpActive = smtpAccounts.stream().filter(SMTPAccount::isActive).count();
        long smtpInactive = smtpAccounts.size() - smtpActive;

        long recipientsSent = recipients.stream().filter(Recipient::isSent).count();
        long recipientsUnsent = recipients.size() - recipientsSent;

        model.addAttribute("smtpAccounts", smtpAccounts);
        model.addAttribute("recipients", recipients);
        model.addAttribute("smtpActive", smtpActive);
        model.addAttribute("smtpInactive", smtpInactive);
        model.addAttribute("recipientsSent", recipientsSent);
        model.addAttribute("recipientsUnsent", recipientsUnsent);

        long totalSent = smtpAccounts.stream().mapToLong(SMTPAccount::getSentCount).sum();
        long activeCount = smtpAccounts.stream().filter(SMTPAccount::isActive).count();
        long averageSent = activeCount > 0 ? totalSent / activeCount : 0;

        long reachedLimitCount = smtpAccounts.stream()
                .filter(acc -> acc.getSendLimit() > 0 && acc.getSentCount() >= acc.getSendLimit())
                .count();

        long avgLimit = (long) smtpAccounts.stream()
                .filter(acc -> acc.getSendLimit() > 0)
                .mapToLong(SMTPAccount::getSendLimit)
                .average()
                .orElse(0);

        model.addAttribute("totalSent", totalSent);
        model.addAttribute("averageSent", averageSent);
        model.addAttribute("reachedLimitCount", reachedLimitCount);
        model.addAttribute("avgLimit", avgLimit);

        long totalLimit = smtpAccounts.stream()
                .filter(acc -> acc.getSendLimit() > 0)
                .mapToLong(SMTPAccount::getSendLimit)
                .sum();

        int sentPercentage = (totalLimit > 0) ? (int) ((totalSent * 100.0) / totalLimit) : 0;

        model.addAttribute("totalLimit", totalLimit);
        model.addAttribute("sentPercentage", sentPercentage);

        return "dashboard";
    }

}
