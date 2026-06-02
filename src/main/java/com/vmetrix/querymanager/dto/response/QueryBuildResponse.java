package com.vmetrix.querymanager.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class QueryBuildResponse {

    private String sql;

    private Map<String, Object> parameters;

    private List<String> resolvedTables;
    private List<String> resolvedJoins;
    private QueryMetadata metadata;

    @Data
    @Builder
    public static class QueryMetadata {
        private int columnCount;
        private int filterCount;
        private Instant generatedAt;
    }
}
