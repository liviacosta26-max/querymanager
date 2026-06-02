package com.vmetrix.querymanager.service;

import com.vmetrix.querymanager.dto.request.QueryRequest;
import com.vmetrix.querymanager.dto.response.QueryBuildResponse;
import com.vmetrix.querymanager.dto.response.QueryExecuteResponse;
import com.vmetrix.querymanager.dto.response.ValidationResponse;
import com.vmetrix.querymanager.exception.QueryValidationException;
import com.vmetrix.querymanager.service.query.builder.SqlQueryBuilder;
import com.vmetrix.querymanager.service.query.validator.QueryValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Application-layer service for query operations.
 *
 * <p>Orchestration responsibilities:
 * <ol>
 *   <li>Validate the request via {@link QueryValidator}</li>
 *   <li>Build the SQL via {@link SqlQueryBuilder}</li>
 *   <li>Execute (optional) via {@link NamedParameterJdbcTemplate}</li>
 * </ol>
 *
 * This class intentionally contains no SQL generation logic — it delegates entirely.
 * It is the single entry point for all query operations, making it easy to wrap with
 * caching, auditing, or async execution without touching the engine.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QueryService {

    private final QueryValidator validator;
    private final SqlQueryBuilder sqlQueryBuilder;
    private final NamedParameterJdbcTemplate jdbcTemplate;

    public QueryBuildResponse build(QueryRequest request) {
        validateOrThrow(request);

        SqlQueryBuilder.BuildResult result = sqlQueryBuilder.build(request);
        log.debug("Generated SQL:\n{}", result.getSql());

        return QueryBuildResponse.builder()
                .sql(result.getSql())
                .parameters(result.getParameters())
                .resolvedTables(result.getResolvedTables())
                .resolvedJoins(result.getResolvedJoins())
                .metadata(QueryBuildResponse.QueryMetadata.builder()
                        .columnCount(result.getColumnCount())
                        .filterCount(result.getFilterCount())
                        .generatedAt(Instant.now())
                        .build())
                .build();
    }

    public ValidationResponse validate(QueryRequest request) {
        return validator.validate(request);
    }

    public QueryExecuteResponse execute(QueryRequest request) {
        validateOrThrow(request);

        SqlQueryBuilder.BuildResult result = sqlQueryBuilder.build(request);

        long start = System.currentTimeMillis();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                result.getSql(),
                result.getParameters()
        );
        long elapsed = System.currentTimeMillis() - start;

        return QueryExecuteResponse.builder()
                .sql(result.getSql())
                .rows(rows)
                .rowCount(rows.size())
                .executedAt(Instant.now())
                .executionTimeMs(elapsed)
                .build();
    }

    private void validateOrThrow(QueryRequest request) {
        ValidationResponse validation = validator.validate(request);
        if (!validation.isValid()) {
            String firstError = validation.getErrors().isEmpty()
                    ? "Validation failed"
                    : validation.getErrors().get(0).getMessage();
            throw new QueryValidationException(firstError);
        }
    }
}
