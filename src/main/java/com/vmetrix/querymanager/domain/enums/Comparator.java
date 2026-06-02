package com.vmetrix.querymanager.domain.enums;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public enum Comparator {

    EQUALS          ("string", "number", "date", "timestamp"),
    NOT_EQUALS      ("string", "number", "date", "timestamp"),
    GREATER_THAN    ("number", "date", "timestamp"),
    LESS_THAN       ("number", "date", "timestamp"),
    GREATER_OR_EQUAL("number", "date", "timestamp"),
    LESS_OR_EQUAL   ("number", "date", "timestamp"),
    IN              ("string", "number"),
    NOT_IN          ("string", "number"),
    BETWEEN         ("number", "date"),
    LIKE            ("string"),
    IS_NULL         ("string", "number", "date", "timestamp"),
    IS_NOT_NULL     ("string", "number", "date", "timestamp");

    // Using a plain Set<String> to avoid EnumSet.copyOf() empty-set restriction
    private final Set<String> validTypes;

    Comparator(String... validTypes) {
        this.validTypes = Arrays.stream(validTypes)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }

    public boolean isValidFor(String dataType) {
        return dataType != null && validTypes.contains(dataType.toLowerCase());
    }

    /** camelCase API name used in request JSON and strategy registry. */
    public String toApiValue() {
        String lower = name().toLowerCase();
        // Convert SNAKE_CASE → camelCase: "greater_than" → "greaterThan"
        String[] parts = lower.split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return sb.toString();
    }

    /** Parse from camelCase API value. */
    public static Comparator fromApiValue(String value) {
        if (value == null) throw new IllegalArgumentException("Comparator value must not be null");
        for (Comparator c : values()) {
            if (c.toApiValue().equals(value)) return c;
        }
        throw new IllegalArgumentException("Unknown comparator: '" + value + "'");
    }
}
