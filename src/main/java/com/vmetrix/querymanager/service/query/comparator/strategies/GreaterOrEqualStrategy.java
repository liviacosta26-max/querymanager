package com.vmetrix.querymanager.service.query.comparator.strategies;

import com.vmetrix.querymanager.service.query.builder.ParameterRegistry;
import com.vmetrix.querymanager.service.query.builder.SqlFragment;
import com.vmetrix.querymanager.service.query.comparator.ComparatorStrategy;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class GreaterOrEqualStrategy implements ComparatorStrategy {
    @Override
    public String getComparatorName() {
        return "greaterOrEqual";
    }

    @Override
    public SqlFragment render(String col, Object value, ParameterRegistry reg) {
        String key = reg.next();
        return SqlFragment.of(col + " >= :" + key, Collections.singletonMap(key, value));
    }
}