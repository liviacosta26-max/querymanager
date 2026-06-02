package com.vmetrix.querymanager.metadata.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResolvedRelationshipMetadata {

    private final String relationAlias;
    private final String joinType;

    private final String sourceEntityLogical;
    private final String sourcePhysicalColumn;

    private final String targetEntityLogical;
    private final String targetPhysicalTable;
    private final String targetPhysicalColumn;
    private final String targetEntityAlias;   // SQL alias used in the JOIN clause
}
