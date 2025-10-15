package com.gmail.smtp.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Blocks the app from starting after 31/10/2025 (Africa/Casablanca).
 * Works until inclusive 2025-10-31; refuses starting on/after 2025-11-01.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(name = "expiry.guard.enabled", havingValue = "true", matchIfMissing = true)
public class ExpiryGuard implements ApplicationRunner {

    // Last permitted date (inclusive)
    private static final LocalDate EXPIRY_DATE = LocalDate.of(2025, 12, 31);
    // Use your business timezone to avoid surprises across servers
    private static final ZoneId TZ = ZoneId.of("Africa/Casablanca");

    @Override
    public void run(ApplicationArguments args) {

        LocalDate today = LocalDate.now(TZ);

        if (today.isAfter(EXPIRY_DATE)) {
            String msg = "This application has expired (expiry date: "
                    + EXPIRY_DATE + " " + TZ + ").";
            // Throwing here prevents the app from finishing startup
            throw new IllegalStateException(msg);
        }

        // Optional: warn when within 30 days of expiry
        long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(today, EXPIRY_DATE);
        if (daysLeft >= 0 && daysLeft <= 30) {

            System.err.println("⚠️  Application will expire in " + (daysLeft + 1) + " day(s) (on "
                    + EXPIRY_DATE + " " + TZ + ").");
        }
    }
}
