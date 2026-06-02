package com.vmetrix.querymanager.service.query.validator;

import com.vmetrix.querymanager.domain.enums.Comparator;
import com.vmetrix.querymanager.dto.request.FilterNodeRequest;
import com.vmetrix.querymanager.dto.request.QueryRequest;
import com.vmetrix.querymanager.dto.request.SelectFieldRequest;
import com.vmetrix.querymanager.dto.request.SortRequest;
import com.vmetrix.querymanager.dto.response.ValidationResponse;
import com.vmetrix.querymanager.metadata.cache.MetadataCache;
import com.vmetrix.querymanager.metadata.model.ResolvedColumnMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedEntityMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Validates a {@link QueryRequest} against the current metadata, returning structured errors.
 *
 * <p>Validation rules:
 * <ul>
 *   <li>Every entity alias must exist in metadata (direct entity or relationship alias).</li>
 *   <li>Every field must exist on its entity and be selectable/filterable as appropriate.</li>
 *   <li>Every comparator must be known and valid for the column's data type.</li>
 *   <li>Filter node tree must be structurally valid (group XOR leaf).</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class QueryValidator {

    private final MetadataCache metadataCache;

    public ValidationResponse validate(QueryRequest request) {
        List<ValidationResponse.ValidationError> errors = new ArrayList<>();

        validateSelectFields(request.getSelect(), errors);
        if (request.getFilters() != null) {
            validateFilterNode(request.getFilters(), errors);
        }
        validateSortFields(request.getSorting(), errors);

        return ValidationResponse.builder()
                .valid(errors.isEmpty())
                .errors(errors)
                .build();
    }

    // ----------------------------------------------------------------
    private void validateSelectFields(List<SelectFieldRequest> fields,
                                      List<ValidationResponse.ValidationError> errors) {
        if (fields == null || fields.isEmpty()) {
            errors.add(error(null, null, null, "At least one field must be selected"));
            return;
        }
        for (SelectFieldRequest f : fields) {
            Optional<ResolvedColumnMetadata> col = resolveColumn(f.getEntity(), f.getField());

            if (!col.isPresent()) {
                errors.add(error(
                        f.getEntity(),
                        f.getField(),
                        null,
                        describeNotFound(f.getEntity(), f.getField())
                ));
            } else if (!col.get().isSelectable()) {
                errors.add(error(
                        f.getEntity(),
                        f.getField(),
                        null,
                        "Field '" + f.getField() + "' on '" + f.getEntity() + "' is not selectable"
                ));
            }
        }
    }

    private void validateFilterNode(FilterNodeRequest node,
                                    List<ValidationResponse.ValidationError> errors) {
        if (node.isGroup()) {
            if (node.getConditions() == null || node.getConditions().isEmpty()) {
                errors.add(error(null, null, null, "Filter group with operator '" + node.getOperator() + "' has no conditions"));
                return;
            }
            String op = node.getOperator().toUpperCase();
            if (!op.equals("AND") && !op.equals("OR")) {
                errors.add(error(null, null, null, "Invalid filter operator '" + node.getOperator() + "'. Must be AND or OR"));
            }
            for (FilterNodeRequest child : node.getConditions()) {
                validateFilterNode(child, errors);
            }
        } else if (node.isLeaf()) {
            Optional<ResolvedColumnMetadata> col = resolveColumn(node.getEntity(), node.getField());
            if (!col.isPresent()) {
                errors.add(error(node.getEntity(), node.getField(), node.getComparator(),
                    describeNotFound(node.getEntity(), node.getField())));
                return;
            }
            if (!col.get().isFilterable()) {
                errors.add(error(node.getEntity(), node.getField(), node.getComparator(),
                    "Field '" + node.getField() + "' on '" + node.getEntity() + "' is not filterable"));
                return;
            }
            validateComparator(node, col.get(), errors);
        } else {
            errors.add(error(null, null, null,
                "Filter node must be either a group (operator + conditions) or a leaf (entity + field + comparator + value)"));
        }
    }

    private void validateComparator(FilterNodeRequest node, ResolvedColumnMetadata col,
                                    List<ValidationResponse.ValidationError> errors) {
        Comparator comparator;
        try {
            comparator = Comparator.fromApiValue(node.getComparator());
        } catch (IllegalArgumentException e) {
            errors.add(error(node.getEntity(), node.getField(), node.getComparator(),
                "Unknown comparator '" + node.getComparator() + "'"));
            return;
        }

        if (!comparator.isValidFor(col.getDataType())) {
            errors.add(error(node.getEntity(), node.getField(), node.getComparator(),
                "Comparator '" + node.getComparator() + "' is not valid for " + col.getDataType() + " fields"));
        }
    }

    private void validateSortFields(List<SortRequest> sorts,
                                    List<ValidationResponse.ValidationError> errors) {
        if (sorts == null) return;
        for (SortRequest s : sorts) {
            Optional<ResolvedColumnMetadata> col = resolveColumn(s.getEntity(), s.getField());
            if (!col.isPresent()) {
                errors.add(error(s.getEntity(), s.getField(), null,
                    describeNotFound(s.getEntity(), s.getField())));
            }
        }
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    /**
     * Resolves an entity alias + field to its column metadata.
     * The alias can be a direct entity name (e.g. "transaction") or a relationship alias
     * (e.g. "counterparty" resolving to the PARTY entity).
     */
    private Optional<ResolvedColumnMetadata> resolveColumn(String entityAlias, String fieldName) {
        if (entityAlias == null || fieldName == null) return Optional.empty();

        // Direct entity lookup
        Optional<ResolvedEntityMetadata> entity = metadataCache.findEntity(entityAlias);
        if (entity.isPresent()) {
            return entity.get().findColumn(fieldName);
        }

        // Relationship alias lookup: find a relationship with this alias and use its target entity
        return metadataCache.allEntities().stream()
                .map(e -> e.findRelationship(entityAlias))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .flatMap(rel -> metadataCache.findEntity(rel.getTargetEntityLogical()))
                .flatMap(target -> target.findColumn(fieldName));
    }

    private String describeNotFound(String entity, String field) {
        if (!metadataCache.entityExists(entity) && isNotRelationshipAlias(entity)) {
            return "Entity '" + entity + "' does not exist in the model";
        }
        return "Field '" + field + "' does not exist on entity '" + entity + "'";
    }

    private boolean isNotRelationshipAlias(String alias) {
        return metadataCache.allEntities().stream()
                .noneMatch(e -> e.findRelationship(alias).isPresent());
    }

    private ValidationResponse.ValidationError error(String entity, String field,
                                                       String comparator, String message) {
        return ValidationResponse.ValidationError.builder()
                .entity(entity)
                .field(field)
                .comparator(comparator)
                .message(message)
                .build();
    }
}
