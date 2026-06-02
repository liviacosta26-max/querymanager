package com.vmetrix.querymanager.service.query.comparator.strategies;

import com.vmetrix.querymanager.service.query.builder.ParameterRegistry;
import com.vmetrix.querymanager.service.query.builder.SqlFragment;
import com.vmetrix.querymanager.service.query.comparator.ComparatorStrategy;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NotInStrategy implements ComparatorStrategy {
    @Override
    public String getComparatorName() {
        return "notIn";
    }

    @Override
    public SqlFragment render(String col, Object value, ParameterRegistry reg) {
        List<?> items = ComparatorStrategyHelper.requireList(value, "notIn");
        Map<String, Object> params = new LinkedHashMap<>();
        List<String> placeholders = new ArrayList<>();
        for (Object item : items) {
            String key = reg.next();
            params.put(key, item);
            placeholders.add(":" + key);
        }
        return SqlFragment.of(col + " NOT IN (" + String.join(", ", placeholders) + ")", params);
    }
}