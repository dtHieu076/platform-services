package com.workflowplatform.core.identityaccess.authentication.domain.valueobject;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record AuthenticationEmail(String value) {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public AuthenticationEmail {
        Objects.requireNonNull(value, "email");
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("INVALID_EMAIL_FORMAT: " + value);
        }
    }

    public static AuthenticationEmail of(String value) {
        return new AuthenticationEmail(value);
    }
}