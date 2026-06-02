package com.vmetrix.querymanager.service.query.comparator.strategies;

import com.vmetrix.querymanager.exception.QueryValidationException;

import java.util.List;

final class ComparatorStrategyHelper {
    private ComparatorStrategyHelper() {
    }

    static List<?> requireList(Object value, String comparator) {
        if (!(value instanceof List)) {
            throw new QueryValidationException(
                    "Comparator '" + comparator + "' requires a list value, got: " +
                            (value == null ? "null" : value.getClass().getSimpleName()));
        }
        return (List<?>) value;
    }
}
