package com.vmetrix.querymanager.metadata.model;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;
import java.util.Optional;

@Getter
@Builder
public class ResolvedEntityMetadata {

    private final String logicalName;
    private final String physicalTable;
    private final String defaultAlias;

    /** Key = logical camelCase column name. */
    private final Map<String, ResolvedColumnMetadata> columns;

    /** Key = relation alias (e.g. "counterparty", "issuer"). */
    private final Map<String, ResolvedRelationshipMetadata> relationships;

    public Optional<ResolvedColumnMetadata> findColumn(String logicalName) {
        return Optional.ofNullable(columns.get(logicalName));
    }

    public Optional<ResolvedRelationshipMetadata> findRelationship(String alias) {
        return Optional.ofNullable(relationships.get(alias));
    }

    public boolean hasColumn(String logicalName) {
        return columns.containsKey(logicalName);
    }
}
