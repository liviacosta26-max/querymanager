package com.vmetrix.querymanager.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "QM_ENTITY")
@Getter
@Setter
@NoArgsConstructor
public class QmEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ENTITY_ID")
    private Long entityId;

    /** Logical name used in API requests (e.g. "transaction", "counterparty"). */
    @Column(name = "LOGICAL_NAME", nullable = false, unique = true, length = 100)
    private String logicalName;

    /** Physical table name in the database (e.g. "TRANSACTION"). */
    @Column(name = "PHYSICAL_TABLE", nullable = false, length = 100)
    private String physicalTable;

    /** Default SQL alias used in generated queries (e.g. "t", "i", "p"). */
    @Column(name = "DEFAULT_ALIAS", nullable = false, length = 10)
    private String defaultAlias;

    @Column(name = "DESCRIPTION", length = 500)
    private String description;

    @OneToMany(mappedBy = "entity", fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    private List<QmColumn> columns = new ArrayList<>();
}
