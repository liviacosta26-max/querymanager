package com.vmetrix.querymanager.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class QueryExecuteResponse {
    private String sql;
    private List<Map<String, Object>> rows;
    private int rowCount;
    private Instant executedAt;
    private long executionTimeMs;
}
