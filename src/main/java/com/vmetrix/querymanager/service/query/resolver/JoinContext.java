package com.vmetrix.querymanager.service.query.resolver;

import com.vmetrix.querymanager.metadata.model.ResolvedRelationshipMetadata;
import lombok.Getter;

import java.util.*;

/**
 * Mutable context that tracks which JOINs have been resolved during a single query build.
 *
 * <p>The resolver adds JOINs here; the SQL builder reads them when assembling the FROM clause.
 * Using insertion-ordered LinkedHashMap ensures JOINs appear in a deterministic, dependency-safe order
 * (e.g. INSTRUMENT always before ISSUER, since ISSUER is reachable only via INSTRUMENT).
 */
@Getter
public class JoinContext {

    /** Key = relationAlias (e.g. "instrument", "counterparty"). Insertion-ordered. */
    private final Map<String, ResolvedRelationshipMetadata> resolvedJoins = new LinkedHashMap<>();

    public void addJoin(ResolvedRelationshipMetadata rel) {
        resolvedJoins.putIfAbsent(rel.getRelationAlias(), rel);
    }

    public boolean hasJoin(String relationAlias) {
        return resolvedJoins.containsKey(relationAlias);
    }

    public Collection<ResolvedRelationshipMetadata> allJoins() {
        return Collections.unmodifiableCollection(resolvedJoins.values());
    }
}
