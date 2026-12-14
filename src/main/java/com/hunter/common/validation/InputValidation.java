package com.hunter.common.validation;

import java.util.regex.Pattern;

import com.hunter.common.exception.ApiException;

public final class InputValidation {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[^\\s@]+@[^\\s@]+");
    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
            "(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?");

    private InputValidation() {}

    public static String requireText(String value, int maxLength, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(errorMessage);
        }
        String stripped = value.strip();
        if (stripped.length() > maxLength) {
            throw ApiException.badRequest(errorMessage);
        }
        return stripped;
    }

    public static boolean isValidEmail(String email) {
        return email != null && email.length() <= 255 && EMAIL_PATTERN.matcher(email).matches();
    }

    public static boolean isValidDomain(String domain) {
        return domain != null && domain.length() <= 253 && DOMAIN_PATTERN.matcher(domain).matches();
    }

    public static boolean isValidPassword(String password, int minLength, int maxLength, boolean allowBlankWhitespaceOnly) {
        if (password == null || password.length() < minLength || password.length() > maxLength) {
            return false;
        }
        return allowBlankWhitespaceOnly || !password.isBlank();
    }
}
