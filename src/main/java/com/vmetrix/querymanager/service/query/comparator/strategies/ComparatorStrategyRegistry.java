package com.vmetrix.querymanager.service.query.comparator.strategies;

import com.vmetrix.querymanager.exception.QueryValidationException;
import com.vmetrix.querymanager.service.query.comparator.ComparatorStrategy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registry of all {@link ComparatorStrategy} implementations.
 *
 * <p>Spring auto-discovers every @Component that implements {@link ComparatorStrategy}
 * and injects them as a list. This registry indexes them by name for O(1) lookup.
 *
 * <p>To add a new comparator: implement {@link ComparatorStrategy}, annotate with @Component,
 * and add the camelCase name → type mapping to the metadata table. Zero code changes here.
 */
@Component
public class ComparatorStrategyRegistry {

    private final Map<String, ComparatorStrategy> strategies;

    public ComparatorStrategyRegistry(List<ComparatorStrategy> strategyList) {
        this.strategies = strategyList.stream()
                .collect(Collectors.toMap(
                        ComparatorStrategy::getComparatorName,
                        Function.identity()
                ));
    }

    public ComparatorStrategy getStrategy(String comparatorName) {
        ComparatorStrategy strategy = strategies.get(comparatorName);
        if (strategy == null) {
            throw new QueryValidationException("Unknown comparator: '" + comparatorName + "'");
        }
        return strategy;
    }

    public boolean isKnownComparator(String comparatorName) {
        return strategies.containsKey(comparatorName);
    }

    public List<String> getComparatorNamesForType(String dataType) {
        return strategies.keySet().stream()
                .filter(name -> isValidForType(name, dataType))
                .sorted()
                .collect(Collectors.toList());
    }

    private boolean isValidForType(String comparatorName, String dataType) {
        try {
            com.vmetrix.querymanager.domain.enums.Comparator c =
                com.vmetrix.querymanager.domain.enums.Comparator.fromApiValue(comparatorName);
            return c.isValidFor(dataType);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
