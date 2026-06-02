package com.vmetrix.querymanager.metadata.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResolvedColumnMetadata {
    private final String logicalName;
    private final String physicalName;
    private final String dataType;
    private final boolean primaryKey;
    private final boolean filterable;
    private final boolean selectable;
}
