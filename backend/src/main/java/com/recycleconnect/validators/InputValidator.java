package com.recycleconnect.validators;

import com.recycleconnect.exceptions.ValidationException;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class InputValidator {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");
    private static final Set<String> ALLOWED_DOC_TYPES = Set.of("application/pdf", "image/jpeg", "image/jpg", "image/png");
    private static final Set<String> SUPPORTED_CURRENCIES = Set.of("ETB", "USD", "EUR", "KES");

    private InputValidator() {
    }

    public static void requireNonBlank(Map<String, String> errors, String field, String value, String label, int maxLen) {
        if (value == null || value.isBlank()) {
            errors.put(field, label + " is required");
        } else if (value.trim().length() > maxLen) {
            errors.put(field, label + " must not exceed " + maxLen + " characters");
        }
    }

    public static void validateEmail(Map<String, String> errors, String field, String email) {
        if (email == null || email.isBlank()) {
            errors.put(field, "Email is required");
        } else if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            errors.put(field, "Please enter a valid email address");
        }
    }

    public static void validatePassword(Map<String, String> errors, String field, String password) {
        if (password == null || password.length() < 8) {
            errors.put(field, "Password must be at least 8 characters long");
            return;
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            errors.put(field, "Password must include at least one letter and one number");
        }
    }

    public static void validatePositiveAmount(Map<String, String> errors, String field, BigDecimal value, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            errors.put(field, label + " must be greater than zero");
        }
    }

    public static void validateNonNegativeAmount(Map<String, String> errors, String field, BigDecimal value, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            errors.put(field, label + " cannot be negative");
        }
    }

    public static String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return "ETB";
        }
        String upper = currency.trim().toUpperCase();
        if (!SUPPORTED_CURRENCIES.contains(upper)) {
            throw new ValidationException("Unsupported currency: " + currency, Map.of("currency", "Unsupported currency"));
        }
        return upper;
    }

    public static <E extends Enum<E>> E parseEnum(Map<String, String> errors, String field, String value, Class<E> enumClass, String label) {
        if (value == null || value.isBlank()) {
            errors.put(field, label + " is required");
            return null;
        }
        try {
            return Enum.valueOf(enumClass, value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            errors.put(field, "Invalid " + label.toLowerCase() + ": " + value);
            return null;
        }
    }

    public static void throwIfHasErrors(Map<String, String> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationException("Validation failed", errors);
        }
    }

    public static void validateImageContentType(String contentType) {
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new ValidationException("Only JPEG, PNG, and WebP images are allowed", new LinkedHashMap<>(Map.of("file", "Unsupported image type")));
        }
    }

    public static void validateDocumentContentType(String contentType) {
        if (contentType == null || !ALLOWED_DOC_TYPES.contains(contentType.toLowerCase())) {
            throw new ValidationException("Only PDF, JPEG, and PNG documents are allowed", new LinkedHashMap<>(Map.of("file", "Unsupported document type")));
        }
    }

    public static String clean(String value) {
        return value == null ? null : value.trim();
    }
}
