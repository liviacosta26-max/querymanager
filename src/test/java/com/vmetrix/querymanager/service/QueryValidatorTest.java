package com.vmetrix.querymanager.service;

import com.vmetrix.querymanager.dto.request.FilterNodeRequest;
import com.vmetrix.querymanager.dto.request.QueryRequest;
import com.vmetrix.querymanager.dto.request.SelectFieldRequest;
import com.vmetrix.querymanager.dto.response.ValidationResponse;
import com.vmetrix.querymanager.metadata.cache.MetadataCache;
import com.vmetrix.querymanager.metadata.model.ResolvedColumnMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedEntityMetadata;
import com.vmetrix.querymanager.metadata.model.ResolvedRelationshipMetadata;
import com.vmetrix.querymanager.service.query.validator.QueryValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class QueryValidatorTest {

    @Mock
    MetadataCache metadataCache;

    QueryValidator validator;

    private ResolvedEntityMetadata txnEntity;
    private ResolvedEntityMetadata partyEntity;

    @BeforeEach
    void setUp() {
        validator = new QueryValidator(metadataCache);

        ResolvedColumnMetadata txnId = col("txnId", "number", true, false);
        ResolvedColumnMetadata status = col("status", "string", false, true);
        ResolvedColumnMetadata amount = col("amount", "number", false, true);
        ResolvedColumnMetadata createdAt = col("createdAt", "timestamp", false, true);

        Map<String, ResolvedColumnMetadata> mapParams = new HashMap<>();
        mapParams.put("txnId", txnId);
        mapParams.put("status", status);
        mapParams.put("amount", amount);
        mapParams.put("createdAt", createdAt);

        ResolvedColumnMetadata partyName = col("partyName", "string", false, true);
        ResolvedColumnMetadata country = col("country", "string", false, true);

        Map<String, ResolvedColumnMetadata> mapParamsPartyNameCountry = new HashMap<>();
        mapParamsPartyNameCountry.put("partyName", partyName);
        mapParamsPartyNameCountry.put("country", country);

        txnEntity = entityWith("transaction", "t",
                mapParams,
                Collections.singletonMap("counterparty", relationship("counterparty", "transaction", "party")));


        partyEntity = entityWith("party", "p",
                mapParamsPartyNameCountry,
                Collections.emptyMap());

        when(metadataCache.findEntity("transaction")).thenReturn(Optional.of(txnEntity));
        when(metadataCache.findEntity("party")).thenReturn(Optional.of(partyEntity));
        when(metadataCache.findEntity("counterparty")).thenReturn(Optional.empty());
        when(metadataCache.allEntities()).thenReturn(Arrays.asList(txnEntity, partyEntity));
        when(metadataCache.entityExists("transaction")).thenReturn(true);
        when(metadataCache.entityExists("party")).thenReturn(true);
        when(metadataCache.entityExists("counterparty")).thenReturn(false);
        when(metadataCache.entityExists("unknown")).thenReturn(false);
    }

    // ---- Happy paths ----

    @Test
    void validate_withValidSelectOnly_returnsValid() {
        QueryRequest req = requestWith(selectField("transaction", "status"), null);
        assertThat(validator.validate(req).isValid()).isTrue();
    }

    @Test
    void validate_withValidFilterEquals_returnsValid() {
        FilterNodeRequest filter = leafFilter("transaction", "status", "equals", "SETTLED");
        QueryRequest req = requestWith(selectField("transaction", "amount"), filter);
        assertThat(validator.validate(req).isValid()).isTrue();
    }

    @Test
    void validate_withNestedAndOrFilters_returnsValid() {
        FilterNodeRequest inner = groupFilter("OR",
                leafFilter("transaction", "amount", "greaterThan", 1000),
                leafFilter("transaction", "status", "equals", "SETTLED"));
        FilterNodeRequest outer = groupFilter("AND",
                leafFilter("transaction", "status", "equals", "PENDING"),
                inner);
        QueryRequest req = requestWith(selectField("transaction", "amount"), outer);
        assertThat(validator.validate(req).isValid()).isTrue();
    }

    @Test
    void validate_withRelationshipAlias_resolvesThroughRelationship() {
        FilterNodeRequest filter = leafFilter("counterparty", "country", "equals", "CL");
        QueryRequest req = requestWith(selectField("transaction", "amount"), filter);
        assertThat(validator.validate(req).isValid()).isTrue();
    }

    // ---- Error cases ----

    @Test
    void validate_withUnknownEntity_returnsError() {
        QueryRequest req = requestWith(selectField("unknown", "field"), null);
        when(metadataCache.findEntity("unknown")).thenReturn(Optional.empty());
        ValidationResponse result = validator.validate(req);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrors()).isNotEmpty();
    }

    @Test
    void validate_withUnknownField_returnsError() {
        QueryRequest req = requestWith(selectField("transaction", "nonExistentField"), null);
        ValidationResponse result = validator.validate(req);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrors().get(0).getMessage()).contains("nonExistentField");
    }

    @Test
    void validate_withInvalidComparatorForType_returnsError() {
        // "greaterThan" is not valid for string fields
        FilterNodeRequest filter = leafFilter("transaction", "status", "greaterThan", "X");
        QueryRequest req = requestWith(selectField("transaction", "status"), filter);
        ValidationResponse result = validator.validate(req);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrors().get(0).getMessage()).contains("greaterThan");
    }

    @Test
    void validate_withUnknownComparator_returnsError() {
        FilterNodeRequest filter = leafFilter("transaction", "amount", "INVALID_OP", 100);
        QueryRequest req = requestWith(selectField("transaction", "amount"), filter);
        ValidationResponse result = validator.validate(req);
        assertThat(result.isValid()).isFalse();
    }

    @Test
    void validate_withEmptySelectList_returnsError() {
        QueryRequest req = new QueryRequest();
        req.setSelect(Collections.emptyList());
        ValidationResponse result = validator.validate(req);
        assertThat(result.isValid()).isFalse();
    }

    @Test
    void validate_withInvalidGroupOperator_returnsError() {
        FilterNodeRequest badGroup = new FilterNodeRequest();
        badGroup.setOperator("XOR");
        badGroup.setConditions(Arrays.asList(leafFilter("transaction", "status", "equals", "SETTLED")));
        QueryRequest req = requestWith(selectField("transaction", "amount"), badGroup);
        ValidationResponse result = validator.validate(req);
        assertThat(result.isValid()).isFalse();
    }

    @Test
    void validate_returnsMultipleErrorsAtOnce() {
        // Two bad fields in select — should report both
        SelectFieldRequest bad1 = selectField("transaction", "badField1");
        SelectFieldRequest bad2 = selectField("transaction", "badField2");
        QueryRequest req = new QueryRequest();
        req.setSelect(Arrays.asList(bad1, bad2));
        ValidationResponse result = validator.validate(req);
        assertThat(result.getErrors()).hasSizeGreaterThanOrEqualTo(2);
    }

    // ---- Builders ----

    private QueryRequest requestWith(SelectFieldRequest select, FilterNodeRequest filter) {
        QueryRequest req = new QueryRequest();
        req.setSelect(Arrays.asList(select));
        req.setFilters(filter);
        return req;
    }

    private SelectFieldRequest selectField(String entity, String field) {
        SelectFieldRequest s = new SelectFieldRequest();
        s.setEntity(entity);
        s.setField(field);
        return s;
    }

    private FilterNodeRequest leafFilter(String entity, String field, String comparator, Object value) {
        FilterNodeRequest f = new FilterNodeRequest();
        f.setEntity(entity);
        f.setField(field);
        f.setComparator(comparator);
        f.setValue(value);
        return f;
    }

    private FilterNodeRequest groupFilter(String operator, FilterNodeRequest... children) {
        FilterNodeRequest g = new FilterNodeRequest();
        g.setOperator(operator);
        g.setConditions(Arrays.asList(children));
        return g;
    }

    private ResolvedColumnMetadata col(String name, String type, boolean pk, boolean filterable) {
        return ResolvedColumnMetadata.builder()
                .logicalName(name).physicalName(name.toUpperCase())
                .dataType(type).primaryKey(pk).filterable(filterable).selectable(true)
                .build();
    }

    private ResolvedEntityMetadata entityWith(String name, String alias,
                                               Map<String, ResolvedColumnMetadata> cols,
                                               Map<String, ResolvedRelationshipMetadata> rels) {
        return ResolvedEntityMetadata.builder()
                .logicalName(name).physicalTable(name.toUpperCase())
                .defaultAlias(alias).columns(cols).relationships(rels)
                .build();
    }

    private ResolvedRelationshipMetadata relationship(String alias, String source, String target) {
        return ResolvedRelationshipMetadata.builder()
                .relationAlias(alias).joinType("LEFT")
                .sourceEntityLogical(source).sourcePhysicalColumn("COUNTERPARTY_ID")
                .targetEntityLogical(target).targetPhysicalTable("PARTY")
                .targetPhysicalColumn("PARTY_ID").targetEntityAlias(alias)
                .build();
    }
}
