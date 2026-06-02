package com.vmetrix.querymanager.service.query.comparator.strategies;

import com.vmetrix.querymanager.service.query.builder.ParameterRegistry;
import com.vmetrix.querymanager.service.query.builder.SqlFragment;
import com.vmetrix.querymanager.service.query.comparator.ComparatorStrategy;
import org.springframework.stereotype.Component;

@Component
public class IsNullStrategy implements ComparatorStrategy {
    @Override
    public String getComparatorName() {
        return "isNull";
    }

    @Override
    public SqlFragment render(String col, Object value, ParameterRegistry reg) {
        return SqlFragment.noParams(col + " IS NULL");
    }
}
