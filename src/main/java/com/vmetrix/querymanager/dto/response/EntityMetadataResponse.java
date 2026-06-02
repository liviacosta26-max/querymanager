package com.vmetrix.querymanager.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class EntityMetadataResponse {

    private String entity;
    private String physicalTable;
    private String alias;
    private List<FieldMetadata> fields;
    private List<RelationMetadata> relations;

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FieldMetadata {
        private String name;
        private String physicalName;
        private String type;
        private boolean primaryKey;
        private boolean filterable;
        private boolean selectable;
    }

    @Data
    @Builder
    public static class RelationMetadata {
        private String alias;
        private String targetEntity;
        private String joinType;
        private String sourceField;
        private String targetField;
    }
}
