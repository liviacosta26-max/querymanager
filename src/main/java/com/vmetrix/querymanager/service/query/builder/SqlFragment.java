package com.vmetrix.querymanager.service.query.builder;

import lombok.Getter;

import java.util.*;

/**
 * Immutable value object that carries a SQL fragment (never containing inlined values)
 * and its associated named bind parameters.
 *
 * <p>Examples:
 * <pre>
 *   sql        = "t.STATUS = :p1"
 *   parameters = { "p1": "SETTLED" }
 *
 *   sql        = "t.AMOUNT IN (:p2, :p3)"
 *   parameters = { "p2": 1000000, "p3": 2000000 }
 * </pre>
 */
@Getter
public final class SqlFragment {

    private final String sql;
    private final Map<String, Object> parameters;

    private SqlFragment(String sql, Map<String, Object> parameters) {
        this.sql = sql;
        this.parameters = Collections.unmodifiableMap(parameters);
    }

    public static SqlFragment of(String sql, Map<String, Object> parameters) {
        return new SqlFragment(sql, new LinkedHashMap<>(parameters));
    }

    public static SqlFragment noParams(String sql) {
        return new SqlFragment(sql, Collections.emptyMap());
    }

    /** Combines multiple fragments with a logical operator (AND / OR) wrapped in parentheses. */
    public static SqlFragment combine(List<SqlFragment> fragments, String operator) {
        if (fragments.isEmpty()) return noParams("");

        StringBuilder sql = new StringBuilder("(");
        Map<String, Object> combined = new LinkedHashMap<>();

        for (int i = 0; i < fragments.size(); i++) {
            SqlFragment f = fragments.get(i);
            if (i > 0) sql.append(" ").append(operator).append(" ");
            sql.append(f.getSql());
            combined.putAll(f.getParameters());
        }
        sql.append(")");

        return new SqlFragment(sql.toString(), combined);
    }
}
