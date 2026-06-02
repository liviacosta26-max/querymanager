package com.vmetrix.querymanager.service.query.builder;

import com.vmetrix.querymanager.dto.request.QueryRequest;
import com.vmetrix.querymanager.dto.request.SelectFieldRequest;
import com.vmetrix.querymanager.dto.request.SortRequest;
import com.vmetrix.querymanager.exception.QueryValidationException;
import com.vmetrix.querymanager.metadata.cache.MetadataCache;
import com.vmetrix.querymanager.metadata.model.ResolvedColumnMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedEntityMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedRelationshipMetadata;
import com.vmetrix.querymanager.service.query.resolver.JoinContext;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;
import java.util.Optional;

/**
 * Assembles the final SQL string from individually resolved parts.
 *
 * <p>Responsibilities (each encapsulated in its own method):
 * <ol>
 *   <li>SELECT clause — maps logical fields to "alias.PHYSICAL_NAME [AS alias]"</li>
 *   <li>FROM clause  — root entity with its SQL alias</li>
 *   <li>JOIN clauses — from resolved {@link JoinContext}</li>
 *   <li>WHERE clause — from the pre-built {@link SqlFragment}</li>
 *   <li>ORDER BY     — maps logical sort fields to physical columns</li>
 *   <li>FETCH FIRST  — applies maxResults</li>
 * </ol>
 */
@Component
@RequiredArgsConstructor
public class SqlQueryBuilder {

    private final MetadataCache metadataCache;
    private final FilterClauseBuilder filterClauseBuilder;

    public BuildResult build(QueryRequest request) {
        ParameterRegistry registry = new ParameterRegistry();
        JoinContext joinContext = new JoinContext();

        // 1. Determine root entity
        String rootAlias = inferRootEntity(request);
        ResolvedEntityMetadata rootEntity = metadataCache.findEntity(rootAlias)
                .orElseThrow(() -> new QueryValidationException("Root entity '" + rootAlias + "' not found"));

        // 2. Build SELECT
        String selectClause = buildSelectClause(request.getSelect(), joinContext);

        // 3. Build WHERE (also populates joinContext with needed JOINs)
        SqlFragment whereFragment = null;
        int filterCount = 0;
        if (request.getFilters() != null) {
            whereFragment = filterClauseBuilder.build(request.getFilters(), joinContext, registry);
            filterCount = countFilters(request.getFilters());
        }

        // 4. Build JOIN clause (after SELECT and WHERE have both registered their aliases)
        registerSelectJoins(request.getSelect(), joinContext);
        String joinClause = buildJoinClause(joinContext, rootEntity);

        // 5. Build ORDER BY
        String orderByClause = buildOrderByClause(request.getSorting());

        // 6. Assemble SQL
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(selectClause);
        sql.append("\nFROM ").append(rootEntity.getPhysicalTable()).append(" ").append(rootEntity.getDefaultAlias());
        if (!joinClause.isEmpty()) sql.append("\n").append(joinClause);
        if (whereFragment != null && !whereFragment.getSql().isEmpty()) {
            sql.append("\nWHERE ").append(whereFragment.getSql());
        }
        if (!orderByClause.isEmpty()) sql.append("\nORDER BY ").append(orderByClause);
        if (request.getMaxResults() != null) {
            sql.append("\nFETCH FIRST ").append(request.getMaxResults()).append(" ROWS ONLY");
        }

        Map<String, Object> parameters = whereFragment != null
                ? new LinkedHashMap<>(whereFragment.getParameters())
                : Collections.emptyMap();

        List<String> resolvedTables = resolveTableNames(rootEntity, joinContext);
        List<String> resolvedJoinStrings = buildJoinStrings(joinContext, rootEntity);

        return BuildResult.builder()
                .sql(sql.toString())
                .parameters(parameters)
                .resolvedTables(resolvedTables)
                .resolvedJoins(resolvedJoinStrings)
                .columnCount(request.getSelect().size())
                .filterCount(filterCount)
                .build();
    }

    // ----------------------------------------------------------------
    // SELECT
    // ----------------------------------------------------------------

    private String buildSelectClause(List<SelectFieldRequest> fields, JoinContext joinContext) {
        return fields.stream()
                .map(f -> resolveSelectExpression(f, joinContext))
                .collect(Collectors.joining(", "));
    }

    private String resolveSelectExpression(SelectFieldRequest f, JoinContext joinContext) {
        ResolvedEntityMetadata entity = resolveEntityByAlias(f.getEntity());
        ResolvedColumnMetadata column = entity.findColumn(f.getField())
                .orElseThrow(() -> new QueryValidationException(
                    "Field '" + f.getField() + "' not found on entity '" + f.getEntity() + "'"));

        String sqlAlias = resolveSqlAlias(f.getEntity(), entity);
        String expression = sqlAlias + "." + column.getPhysicalName();

        return f.getAlias() != null
                ? expression + " AS " + f.getAlias()
                : expression;
    }

    // ----------------------------------------------------------------
    // JOIN
    // ----------------------------------------------------------------

    private void registerSelectJoins(List<SelectFieldRequest> fields, JoinContext joinContext) {
        for (SelectFieldRequest f : fields) {
            registerRequiredJoins(f.getEntity(), joinContext);
        }
    }

    /**
     * Registers all JOINs needed to reach {@code alias} — handles transitive paths.
     * E.g. "issuer" lives on INSTRUMENT; so INSTRUMENT must be joined before ISSUER.
     */
    private void registerRequiredJoins(String alias, JoinContext joinContext) {
        if (metadataCache.findEntity(alias).isPresent()) return; // direct entity, no JOIN needed

        for (ResolvedEntityMetadata sourceEntity : metadataCache.allEntities()) {
            Optional<ResolvedRelationshipMetadata> rel = sourceEntity.findRelationship(alias);
            if (rel.isPresent()) {
                // Ensure the source of this relationship is itself reachable first
                registerRequiredJoins(rel.get().getSourceEntityLogical(), joinContext);
                joinContext.addJoin(rel.get());
                return;
            }
        }
    }

    private String buildJoinClause(JoinContext joinContext, ResolvedEntityMetadata rootEntity) {
        return buildJoinStrings(joinContext, rootEntity).stream()
                .collect(Collectors.joining("\n"));
    }

    private List<String> buildJoinStrings(JoinContext joinContext, ResolvedEntityMetadata rootEntity) {
        List<String> joins = new ArrayList<>();
        for (ResolvedRelationshipMetadata rel : joinContext.allJoins()) {
            // Determine the source alias (could be root or an intermediate join)
            String sourceAlias = resolveSourceAlias(rel, rootEntity, joinContext);
            String joinLine = rel.getJoinType() + " JOIN " +
                    rel.getTargetPhysicalTable() + " " + rel.getTargetEntityAlias() +
                    " ON " + sourceAlias + "." + rel.getSourcePhysicalColumn() +
                    " = " + rel.getTargetEntityAlias() + "." + rel.getTargetPhysicalColumn();
            joins.add(joinLine);
        }
        return joins;
    }

    private String resolveSourceAlias(ResolvedRelationshipMetadata rel,
                                       ResolvedEntityMetadata rootEntity,
                                       JoinContext joinContext) {
        // Source entity is the root → use root alias
        if (rel.getSourceEntityLogical().equals(rootEntity.getLogicalName())) {
            return rootEntity.getDefaultAlias();
        }
        // Source entity is an already-joined entity → use its relation alias
        return joinContext.getResolvedJoins().values().stream()
                .filter(j -> j.getTargetEntityLogical().equals(rel.getSourceEntityLogical()))
                .map(ResolvedRelationshipMetadata::getRelationAlias)
                .findFirst()
                .orElse(metadataCache.findEntity(rel.getSourceEntityLogical())
                        .map(ResolvedEntityMetadata::getDefaultAlias)
                        .orElse(rel.getSourceEntityLogical()));
    }

    // ----------------------------------------------------------------
    // ORDER BY
    // ----------------------------------------------------------------

    private String buildOrderByClause(List<SortRequest> sorts) {
        if (sorts == null || sorts.isEmpty()) return "";
        return sorts.stream()
                .map(s -> {
                    ResolvedEntityMetadata entity = resolveEntityByAlias(s.getEntity());
                    ResolvedColumnMetadata col = entity.findColumn(s.getField())
                            .orElseThrow(() -> new QueryValidationException(
                                "Sort field '" + s.getField() + "' not found on '" + s.getEntity() + "'"));
                    String sqlAlias = resolveSqlAlias(s.getEntity(), entity);
                    return sqlAlias + "." + col.getPhysicalName() + " " + s.getDirection().toUpperCase();
                })
                .collect(Collectors.joining(", "));
    }

    // ----------------------------------------------------------------
    // Utility
    // ----------------------------------------------------------------

    private String inferRootEntity(QueryRequest request) {
        Set<String> aliases = new LinkedHashSet<>();
        request.getSelect().forEach(f -> aliases.add(f.getEntity()));
        if (aliases.contains("transaction")) return "transaction";
        if (aliases.contains("instrument"))  return "instrument";
        return aliases.iterator().next();
    }

    private ResolvedEntityMetadata resolveEntityByAlias(String alias) {
        Optional<ResolvedEntityMetadata> direct = metadataCache.findEntity(alias);
        if (direct.isPresent()) return direct.get();

        return metadataCache.allEntities().stream()
                .map(e -> e.findRelationship(alias))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .flatMap(rel -> metadataCache.findEntity(rel.getTargetEntityLogical()))
                .orElseThrow(() -> new QueryValidationException(
                        "Entity or alias '" + alias + "' not found"));
    }

    private String resolveSqlAlias(String requestedAlias, ResolvedEntityMetadata resolvedEntity) {
        if (metadataCache.findEntity(requestedAlias).isPresent()) {
            return resolvedEntity.getDefaultAlias();
        }
        return requestedAlias; // relation alias doubles as SQL alias
    }

    private List<String> resolveTableNames(ResolvedEntityMetadata root, JoinContext joinContext) {
        List<String> tables = new ArrayList<>();
        tables.add(root.getPhysicalTable());
        joinContext.allJoins().forEach(j -> tables.add(j.getTargetPhysicalTable()));
        return tables;
    }

    private int countFilters(com.vmetrix.querymanager.dto.request.FilterNodeRequest node) {
        if (node == null) return 0;
        if (node.isLeaf()) return 1;
        if (node.isGroup()) {
            return node.getConditions().stream().mapToInt(this::countFilters).sum();
        }
        return 0;
    }

    // ----------------------------------------------------------------
    // Build result container
    // ----------------------------------------------------------------

    @Getter
    @Builder
    
    public static class BuildResult {
        String sql;
        Map<String, Object> parameters;
        List<String> resolvedTables;
        List<String> resolvedJoins;
        int columnCount;
        int filterCount;
    }
}
