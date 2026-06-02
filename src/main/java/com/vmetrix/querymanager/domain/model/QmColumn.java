package com.vmetrix.querymanager.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name = "QM_COLUMN")
@Getter
@Setter
@NoArgsConstructor
public class QmColumn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "COLUMN_ID")
    private Long columnId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ENTITY_ID", nullable = false)
    private QmEntity entity;

    /** camelCase logical name used in API requests (e.g. "txnDate"). */
    @Column(name = "LOGICAL_NAME", nullable = false, length = 100)
    private String logicalName;

    /** Physical SNAKE_CASE column name in the DB (e.g. "TXN_DATE"). */
    @Column(name = "PHYSICAL_NAME", nullable = false, length = 100)
    private String physicalName;

    /** Data type for comparator validation: string | number | date | timestamp | boolean */
    @Column(name = "DATA_TYPE", nullable = false, length = 20)
    private String dataType;

    @Column(name = "IS_PK", nullable = false)
    private boolean primaryKey;

    @Column(name = "IS_FILTERABLE", nullable = false)
    private boolean filterable;

    @Column(name = "IS_SELECTABLE", nullable = false)
    private boolean selectable;

    /** Logical entity name of the FK target, if this column is a foreign key. */
    @Column(name = "FK_TARGET_ENTITY", length = 100)
    private String fkTargetEntity;

    /** Logical column name of the FK target. */
    @Column(name = "FK_TARGET_COLUMN", length = 100)
    private String fkTargetColumn;

    @Column(name = "DESCRIPTION", length = 500)
    private String description;
}
