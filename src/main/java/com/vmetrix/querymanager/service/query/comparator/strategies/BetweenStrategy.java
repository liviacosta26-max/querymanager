package com.vmetrix.querymanager.service.query.comparator.strategies;

import com.vmetrix.querymanager.exception.QueryValidationException;
import com.vmetrix.querymanager.service.query.builder.ParameterRegistry;
import com.vmetrix.querymanager.service.query.builder.SqlFragment;
import com.vmetrix.querymanager.service.query.comparator.ComparatorStrategy;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class BetweenStrategy implements ComparatorStrategy {
    @Override
    public String getComparatorName() {
        return "between";
    }

    @Override
    public SqlFragment render(String col, Object value, ParameterRegistry reg) {
        List<?> items = ComparatorStrategyHelper.requireList(value, "between");
        if (items.size() != 2) {
            throw new QueryValidationException("'between' comparator requires exactly 2 values, got " + items.size());
        }
        String k1 = reg.next(), k2 = reg.next();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(k1, items.get(0));
        params.put(k2, items.get(1));
        return SqlFragment.of(col + " BETWEEN :" + k1 + " AND :" + k2, params);
    }
}