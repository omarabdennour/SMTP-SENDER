package com.gmail.smtp.util;

import java.util.Set;
import java.util.regex.Pattern;

public class EmailValidatorUtil {

    // Regex with support for subdomains
    private static final String EMAIL_REGEX =
            "^[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)*\\.[a-zA-Z]{2,}$";

    private static final Pattern EMAIL_PATTERN = Pattern.compile(EMAIL_REGEX);

    // Common known domains
    private static final Set<String> KNOWN_DOMAINS = Set.of(
            "gmail.com",
            "yahoo.com",
            "hotmail.com",
            "outlook.com",
            "live.com"
    );

    /**
     * Vérifie si l'adresse e-mail est syntaxiquement valide.
     */
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Vérifie si l'e-mail est vide, null ou mal formé.
     */
    public static boolean isInvalidEmail(String email) {
        return !isValidEmail(email);
    }

    /**
     * Vérifie si l'e-mail appartient à un domaine courant connu.
     */
    public static boolean isFromKnownDomain(String email) {
        if (!isValidEmail(email)) return false;
        String domain = email.substring(email.lastIndexOf('@') + 1).toLowerCase();
        return KNOWN_DOMAINS.contains(domain);
    }

    /**
     * Nettoie les e-mails (trim, suppression des espaces invisibles, lower case).
     */
    public static String normalize(String email) {
        if (email == null) return null;
        return email.replaceAll("[\\u200B\\u00A0]", "") // remove zero-width / non-breaking spaces
                .trim()
                .toLowerCase();
    }
}
