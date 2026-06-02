package com.vmetrix.querymanager.metadata.cache;

import com.vmetrix.querymanager.domain.model.QmColumn;
import com.vmetrix.querymanager.domain.model.QmEntity;
import com.vmetrix.querymanager.domain.model.QmRelationship;
import com.vmetrix.querymanager.metadata.loader.MetadataLoader;
import com.vmetrix.querymanager.metadata.model.ResolvedColumnMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedEntityMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedRelationshipMetadata;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class MetadataCache {

    private final MetadataLoader metadataLoader;

    private volatile Map<String, ResolvedEntityMetadata> entityCache = Collections.emptyMap();

    @EventListener(ApplicationReadyEvent.class)
    public void loadOnStartup() {
        reload();
    }

    /** Reloads metadata from the database and atomically replaces the cache. */
    public synchronized void reload() {
        log.info("Loading metadata from database...");
        List<QmEntity>       entities      = metadataLoader.loadAllEntities();
        List<QmRelationship> relationships = metadataLoader.loadAllRelationships();

        Map<String, ResolvedEntityMetadata> newCache = buildCache(entities, relationships);
        this.entityCache = Collections.unmodifiableMap(newCache);
        log.info("Metadata loaded: {} entities, {} relationships", newCache.size(), relationships.size());
    }

    public Optional<ResolvedEntityMetadata> findEntity(String logicalName) {
        return Optional.ofNullable(entityCache.get(logicalName));
    }

    public Collection<ResolvedEntityMetadata> allEntities() {
        return entityCache.values();
    }

    public boolean entityExists(String logicalName) {
        return entityCache.containsKey(logicalName);
    }

    // ----------------------------------------------------------------
    // Cache construction
    // ----------------------------------------------------------------

    private Map<String, ResolvedEntityMetadata> buildCache(List<QmEntity> entities,
                                                            List<QmRelationship> relationships) {
        // Pre-build column maps per entity (logicalName → physicalName) for FK resolution
        Map<String, Map<String, String>> physicalColumnsByEntity = new HashMap<>();
        Map<String, String> defaultAliasByEntity = new HashMap<>();
        Map<String, String> physicalTableByEntity = new HashMap<>();

        for (QmEntity entity : entities) {
            Map<String, String> colMap = entity.getColumns().stream()
                    .collect(Collectors.toMap(QmColumn::getLogicalName, QmColumn::getPhysicalName));
            physicalColumnsByEntity.put(entity.getLogicalName(), colMap);
            defaultAliasByEntity.put(entity.getLogicalName(), entity.getDefaultAlias());
            physicalTableByEntity.put(entity.getLogicalName(), entity.getPhysicalTable());
        }

        // Group relationships by source entity
        Map<String, List<QmRelationship>> relsBySource = relationships.stream()
                .collect(Collectors.groupingBy(QmRelationship::getSourceEntity));

        Map<String, ResolvedEntityMetadata> cache = new HashMap<>();

        for (QmEntity entity : entities) {
            Map<String, ResolvedColumnMetadata> columns = entity.getColumns().stream()
                    .collect(Collectors.toMap(
                            QmColumn::getLogicalName,
                            c -> ResolvedColumnMetadata.builder()
                                    .logicalName(c.getLogicalName())
                                    .physicalName(c.getPhysicalName())
                                    .dataType(c.getDataType())
                                    .primaryKey(c.isPrimaryKey())
                                    .filterable(c.isFilterable())
                                    .selectable(c.isSelectable())
                                    .build()
                    ));

            List<QmRelationship> entityRels = relsBySource.getOrDefault(entity.getLogicalName(), Collections.emptyList());
            Map<String, ResolvedRelationshipMetadata> rels = buildRelationships(
                    entity, entityRels, columns, physicalColumnsByEntity,
                    physicalTableByEntity, defaultAliasByEntity
            );

            cache.put(entity.getLogicalName(), ResolvedEntityMetadata.builder()
                    .logicalName(entity.getLogicalName())
                    .physicalTable(entity.getPhysicalTable())
                    .defaultAlias(entity.getDefaultAlias())
                    .columns(columns)
                    .relationships(rels)
                    .build());
        }

        return cache;
    }

    private Map<String, ResolvedRelationshipMetadata> buildRelationships(
            QmEntity sourceEntity,
            List<QmRelationship> relationships,
            Map<String, ResolvedColumnMetadata> sourceColumns,
            Map<String, Map<String, String>> physicalColumnsByEntity,
            Map<String, String> physicalTableByEntity,
            Map<String, String> defaultAliasByEntity) {

        Map<String, ResolvedRelationshipMetadata> result = new LinkedHashMap<>();

        for (QmRelationship rel : relationships) {
            ResolvedColumnMetadata sourceCol = sourceColumns.get(rel.getSourceColumn());
            if (sourceCol == null) {
                log.warn("Relationship '{}': source column '{}' not found on entity '{}' — skipped",
                        rel.getRelationAlias(), rel.getSourceColumn(), sourceEntity.getLogicalName());
                continue;
            }

            // Resolve target physical column via the target entity's column map
            Map<String, String> targetCols = physicalColumnsByEntity.getOrDefault(rel.getTargetEntity(), Collections.emptyMap());
            String targetPhysical = targetCols.get(rel.getTargetColumn());
            if (targetPhysical == null) {
                log.warn("Relationship '{}': target column '{}' not found on entity '{}' — skipped",
                        rel.getRelationAlias(), rel.getTargetColumn(), rel.getTargetEntity());
                continue;
            }

            String targetPhysicalTable = physicalTableByEntity.getOrDefault(
                    rel.getTargetEntity(), rel.getTargetEntity().toUpperCase());

            result.put(rel.getRelationAlias(), ResolvedRelationshipMetadata.builder()
                    .relationAlias(rel.getRelationAlias())
                    .joinType(rel.getJoinType())
                    .sourceEntityLogical(sourceEntity.getLogicalName())
                    .sourcePhysicalColumn(sourceCol.getPhysicalName())
                    .targetEntityLogical(rel.getTargetEntity())
                    .targetPhysicalTable(targetPhysicalTable)
                    .targetPhysicalColumn(targetPhysical)
                    .targetEntityAlias(rel.getRelationAlias())
                    .build());
        }

        return result;
    }
}
