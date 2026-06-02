package com.vmetrix.querymanager.service;

import com.vmetrix.querymanager.dto.response.ComparatorsResponse;
import com.vmetrix.querymanager.dto.response.EntityMetadataResponse;
import com.vmetrix.querymanager.metadata.cache.MetadataCache;
import com.vmetrix.querymanager.metadata.model.ResolvedEntityMetadata;
import com.vmetrix.querymanager.domain.enums.Comparator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MetadataService {

    private final MetadataCache metadataCache;

    public List<EntityMetadataResponse> getAllEntities() {
        return metadataCache.allEntities().stream()
                .map(this::toEntityResponse)
                // Use explicit java.util.Comparator to avoid ambiguity with our domain enum
                .sorted(java.util.Comparator.comparing(EntityMetadataResponse::getEntity))
                .collect(Collectors.toList());
    }

    public ComparatorsResponse getComparators() {
        Map<String, List<String>> comparatorsByType = new LinkedHashMap<>();
        comparatorsByType.put("string",    getComparatorsForType("string"));
        comparatorsByType.put("number",    getComparatorsForType("number"));
        comparatorsByType.put("date",      getComparatorsForType("date"));
        comparatorsByType.put("timestamp", getComparatorsForType("timestamp"));
        return ComparatorsResponse.builder().comparatorsByType(comparatorsByType).build();
    }

    public void reloadCache() {
        metadataCache.reload();
    }

    // ----------------------------------------------------------------

    private EntityMetadataResponse toEntityResponse(ResolvedEntityMetadata entity) {
        List<EntityMetadataResponse.FieldMetadata> fields = entity.getColumns().values().stream()
                .map(c -> EntityMetadataResponse.FieldMetadata.builder()
                        .name(c.getLogicalName())
                        .physicalName(c.getPhysicalName())
                        .type(c.getDataType())
                        .primaryKey(c.isPrimaryKey())
                        .filterable(c.isFilterable())
                        .selectable(c.isSelectable())
                        .build())
                .collect(Collectors.toList());

        List<EntityMetadataResponse.RelationMetadata> relations = entity.getRelationships().values().stream()
                .map(r -> EntityMetadataResponse.RelationMetadata.builder()
                        .alias(r.getRelationAlias())
                        .targetEntity(r.getTargetEntityLogical())
                        .joinType(r.getJoinType())
                        .sourceField(r.getSourcePhysicalColumn())
                        .targetField(r.getTargetPhysicalColumn())
                        .build())
                .collect(Collectors.toList());

        return EntityMetadataResponse.builder()
                .entity(entity.getLogicalName())
                .physicalTable(entity.getPhysicalTable())
                .alias(entity.getDefaultAlias())
                .fields(fields)
                .relations(relations)
                .build();
    }

    private List<String> getComparatorsForType(String dataType) {
        return Arrays.stream(Comparator.values())
                .filter(c -> c.isValidFor(dataType))
                .map(Comparator::toApiValue)
                .sorted()
                .collect(Collectors.toList());
    }
}
