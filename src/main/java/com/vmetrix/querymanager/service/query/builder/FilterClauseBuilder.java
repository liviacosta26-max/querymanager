package com.vmetrix.querymanager.service.query.builder;

import com.vmetrix.querymanager.dto.request.FilterNodeRequest;
import com.vmetrix.querymanager.exception.QueryValidationException;
import com.vmetrix.querymanager.metadata.cache.MetadataCache;
import com.vmetrix.querymanager.metadata.model.ResolvedColumnMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedEntityMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedRelationshipMetadata;
import com.vmetrix.querymanager.service.query.comparator.ComparatorStrategy;
import com.vmetrix.querymanager.service.query.comparator.strategies.ComparatorStrategyRegistry;
import com.vmetrix.querymanager.service.query.resolver.JoinContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class FilterClauseBuilder {

    private final MetadataCache metadataCache;
    private final ComparatorStrategyRegistry comparatorRegistry;

    public SqlFragment build(FilterNodeRequest node, JoinContext joinContext, ParameterRegistry registry) {
        if (node.isGroup()) {
            return buildGroup(node, joinContext, registry);
        } else if (node.isLeaf()) {
            return buildLeaf(node, joinContext, registry);
        }
        throw new QueryValidationException(
            "Invalid filter node: must be a group (operator + conditions) or a leaf (entity + field + comparator)");
    }

    // ----------------------------------------------------------------

    private SqlFragment buildGroup(FilterNodeRequest node, JoinContext joinContext, ParameterRegistry registry) {
        String operator = node.getOperator().toUpperCase();
        if (!operator.equals("AND") && !operator.equals("OR")) {
            throw new QueryValidationException("Invalid filter operator: '" + node.getOperator() + "'");
        }
        List<SqlFragment> children = new ArrayList<>();
        for (FilterNodeRequest child : node.getConditions()) {
            SqlFragment childSql = build(child, joinContext, registry);
            if (childSql != null && !childSql.getSql().isEmpty()) {
                children.add(childSql);
            }
        }
        if (children.isEmpty()) return SqlFragment.noParams("");
        if (children.size() == 1) return children.get(0);
        return SqlFragment.combine(children, operator);
    }

    private SqlFragment buildLeaf(FilterNodeRequest node, JoinContext joinContext, ParameterRegistry registry) {
        ResolvedEntityMetadata targetEntity = resolveEntity(node.getEntity());
        ResolvedColumnMetadata column = targetEntity.findColumn(node.getField())
                .orElseThrow(() -> new QueryValidationException(
                    "Field '" + node.getField() + "' not found on entity '" + node.getEntity() + "'"));

        // Register all joins needed to reach this entity alias
        registerRequiredJoins(node.getEntity(), joinContext);

        String sqlAlias = resolveSqlAlias(node.getEntity());
        String columnExpression = sqlAlias + "." + column.getPhysicalName();

        ComparatorStrategy strategy = comparatorRegistry.getStrategy(node.getComparator());
        return strategy.render(columnExpression, node.getValue(), registry);
    }

    // ----------------------------------------------------------------
    // Resolution helpers
    // ----------------------------------------------------------------

    private ResolvedEntityMetadata resolveEntity(String alias) {
        Optional<ResolvedEntityMetadata> direct = metadataCache.findEntity(alias);
        if (direct.isPresent()) return direct.get();

        // Relationship alias → look up the target entity
        return metadataCache.allEntities().stream()
                .map(e -> e.findRelationship(alias))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .flatMap(rel -> metadataCache.findEntity(rel.getTargetEntityLogical()))
                .orElseThrow(() -> new QueryValidationException(
                        "Entity or alias '" + alias + "' not found"));
    }

    private String resolveSqlAlias(String requestedAlias) {
        // If it's a direct entity, use its default alias
        return metadataCache.findEntity(requestedAlias)
                .map(ResolvedEntityMetadata::getDefaultAlias)
                .orElse(requestedAlias); // relationship alias is the SQL alias
    }

    /**
     * Registers all JOINs needed to reach {@code requestedAlias} in the generated query.
     * For direct entities (e.g. "transaction"), no JOIN is needed.
     * For relationship aliases (e.g. "counterparty"), registers the direct JOIN.
     * For transitive aliases (e.g. "issuer" on instrument), also registers the intermediate JOIN.
     */
    private void registerRequiredJoins(String requestedAlias, JoinContext joinContext) {
        if (metadataCache.findEntity(requestedAlias).isPresent()) {
            return; // Direct entity — no JOIN needed from this method
        }

        // Find the relationship definition for this alias
        for (ResolvedEntityMetadata sourceEntity : metadataCache.allEntities()) {
            Optional<ResolvedRelationshipMetadata> rel = sourceEntity.findRelationship(requestedAlias);
            if (rel.isPresent()) {
                ResolvedRelationshipMetadata relationship = rel.get();

                // Ensure the source entity of this relationship is itself reachable
                // (handles transitive: "issuer" is on "instrument", which needs its own join first)
                registerRequiredJoins(relationship.getSourceEntityLogical(), joinContext);

                joinContext.addJoin(relationship);
                return;
            }
        }
    }
}
