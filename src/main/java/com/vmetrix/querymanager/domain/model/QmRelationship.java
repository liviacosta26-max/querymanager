package com.vmetrix.querymanager.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;

@Entity
@Table(name = "QM_RELATIONSHIP")
@Getter
@Setter
@NoArgsConstructor
public class QmRelationship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RELATIONSHIP_ID")
    private Long relationshipId;

    /** Logical name of the entity that owns the FK (e.g. "transaction"). */
    @Column(name = "SOURCE_ENTITY", nullable = false, length = 100)
    private String sourceEntity;

    /** Logical column name of the FK on the source entity (e.g. "counterpartyId"). */
    @Column(name = "SOURCE_COLUMN", nullable = false, length = 100)
    private String sourceColumn;

    /** Logical name of the base target entity (e.g. "party"). */
    @Column(name = "TARGET_ENTITY", nullable = false, length = 100)
    private String targetEntity;

    /** Logical column name on the target entity (e.g. "partyId"). */
    @Column(name = "TARGET_COLUMN", nullable = false, length = 100)
    private String targetColumn;

    /** SQL join type: LEFT, INNER, etc. */
    @Column(name = "JOIN_TYPE", nullable = false, length = 10)
    private String joinType;

    /**
     * The alias by which this relationship is referenced in API requests.
     * E.g. "counterparty" and "issuer" both target the PARTY table but via different FKs.
     * This alias is what disambiguates them.
     */
    @Column(name = "RELATION_ALIAS", nullable = false, unique = true, length = 100)
    private String relationAlias;

    @Column(name = "DESCRIPTION", length = 500)
    private String description;
}
