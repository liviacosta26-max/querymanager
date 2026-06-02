package com.vmetrix.querymanager.service.query.comparator;

import com.vmetrix.querymanager.service.query.builder.ParameterRegistry;
import com.vmetrix.querymanager.service.query.builder.SqlFragment;

public interface ComparatorStrategy {

    String getComparatorName();

    SqlFragment render(String columnExpression, Object value, ParameterRegistry registry);
}
