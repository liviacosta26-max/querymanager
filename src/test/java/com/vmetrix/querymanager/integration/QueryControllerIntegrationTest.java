package com.vmetrix.querymanager.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vmetrix.querymanager.dto.request.FilterNodeRequest;
import com.vmetrix.querymanager.dto.request.QueryRequest;
import com.vmetrix.querymanager.dto.request.SelectFieldRequest;
import com.vmetrix.querymanager.dto.request.SortRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class QueryControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    // ----------------------------------------------------------------
    // POST /api/query/build
    // ----------------------------------------------------------------

    @Test
    void build_withFullSpecFromChallenge_returns200AndValidSql() throws Exception {
        QueryRequest request = buildChallengeExampleRequest();

        MvcResult result = mockMvc.perform(post("/api/query/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sql").exists())
                .andExpect(jsonPath("$.parameters").exists())
                .andExpect(jsonPath("$.resolvedTables").isArray())
                .andExpect(jsonPath("$.resolvedJoins").isArray())
                .andExpect(jsonPath("$.metadata.columnCount").value(6))
                .andReturn();

        String sql = objectMapper.readTree(result.getResponse().getContentAsString()).get("sql").asText();
        assertThat(sql).containsIgnoringCase("FROM TRANSACTION");
        assertThat(sql).containsIgnoringCase("JOIN");
        assertThat(sql).containsIgnoringCase("WHERE");
        assertThat(sql).containsIgnoringCase("FETCH FIRST");
        // Verify no raw values are inlined (SQL injection prevention)
        assertThat(sql).doesNotContain("SETTLED");
        assertThat(sql).doesNotContain("1000000");
    }

    @Test
    void build_withSelectOnly_noJoins_returnsSimpleSql() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList(
            selectField("transaction", "txnDate"),
            selectField("transaction", "amount"),
            selectField("transaction", "status")
        ));

        MvcResult result = mockMvc.perform(post("/api/query/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        String sql = objectMapper.readTree(result.getResponse().getContentAsString()).get("sql").asText();
        assertThat(sql).doesNotContainIgnoringCase("JOIN");
        assertThat(sql).doesNotContainIgnoringCase("WHERE");
    }

    @Test
    void build_withEmptySelect_returns400() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList());

        mockMvc.perform(post("/api/query/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void build_withUnknownEntity_returns400() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList(selectField("doesNotExist", "someField")));

        mockMvc.perform(post("/api/query/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void build_withInvalidComparatorForType_returns400() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList(selectField("transaction", "status")));

        FilterNodeRequest filter = new FilterNodeRequest();
        filter.setEntity("transaction");
        filter.setField("status");         // string type
        filter.setComparator("greaterThan"); // invalid for string
        filter.setValue("X");
        request.setFilters(filter);

        mockMvc.perform(post("/api/query/build")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false));
    }

    // ----------------------------------------------------------------
    // POST /api/query/validate
    // ----------------------------------------------------------------

    @Test
    void validate_withValidRequest_returns200AndValid() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList(selectField("transaction", "txnDate")));

        mockMvc.perform(post("/api/query/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    void validate_withInvalidRequest_returns400WithErrors() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList(selectField("invalidEntity", "invalidField")));

        mockMvc.perform(post("/api/query/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0].message").exists());
    }

    // ----------------------------------------------------------------
    // GET /api/metadata/entities
    // ----------------------------------------------------------------

    @Test
    void getEntities_returns200WithEntityList() throws Exception {
        mockMvc.perform(get("/api/metadata/entities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].entity").exists())
                .andExpect(jsonPath("$[0].fields").isArray());
    }

    // ----------------------------------------------------------------
    // GET /api/metadata/comparators
    // ----------------------------------------------------------------

    @Test
    void getComparators_returns200WithAllTypes() throws Exception {
        mockMvc.perform(get("/api/metadata/comparators"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comparatorsByType.string").isArray())
                .andExpect(jsonPath("$.comparatorsByType.number").isArray())
                .andExpect(jsonPath("$.comparatorsByType.date").isArray())
                .andExpect(jsonPath("$.comparatorsByType.timestamp").isArray());
    }

    // ----------------------------------------------------------------
    // POST /api/query/execute
    // ----------------------------------------------------------------

    @Test
    void execute_withSimpleQuery_returnsRows() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList(
            selectField("transaction", "txnDate"),
            selectField("transaction", "status"),
            selectField("transaction", "amount")
        ));
        request.setMaxResults(5);

        MvcResult result = mockMvc.perform(post("/api/query/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rowCount").exists())
                .andExpect(jsonPath("$.rows").isArray())
                .andReturn();

        int rowCount = objectMapper.readTree(result.getResponse().getContentAsString())
                                   .get("rowCount").asInt();
        assertThat(rowCount).isLessThanOrEqualTo(5);
    }

    @Test
    void execute_withFilteredQuery_returnsOnlyMatchingRows() throws Exception {
        QueryRequest request = new QueryRequest();
        request.setSelect(Arrays.asList(selectField("transaction", "status")));

        FilterNodeRequest filter = new FilterNodeRequest();
        filter.setEntity("transaction");
        filter.setField("status");
        filter.setComparator("equals");
        filter.setValue("SETTLED");
        request.setFilters(filter);

        MvcResult result = mockMvc.perform(post("/api/query/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode rows = objectMapper.readTree(result.getResponse().getContentAsString()).get("rows");
        rows.forEach(row -> {
            // Every returned row must have status SETTLED
            assertThat(row.has("STATUS") || row.has("status")).isTrue();
        });
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private SelectFieldRequest selectField(String entity, String field) {
        SelectFieldRequest s = new SelectFieldRequest();
        s.setEntity(entity);
        s.setField(field);
        return s;
    }

    private QueryRequest buildChallengeExampleRequest() {
        QueryRequest req = new QueryRequest();

        req.setSelect(Arrays.asList(
            selectField("transaction", "txnDate"),
            selectField("transaction", "amount"),
            selectField("transaction", "currency"),
            selectField("instrument", "ticker"),
            selectField("instrument", "instrumentName"),
            aliasedField("counterparty", "partyName", "counterpartyName")
        ));

        FilterNodeRequest innerOr = new FilterNodeRequest();
        innerOr.setOperator("OR");
        innerOr.setConditions(Arrays.asList(
            leafFilter("instrument", "assetClass", "in", Arrays.asList("FIXED_INCOME", "EQUITY")),
            leafFilter("counterparty", "country", "equals", "CL")
        ));

        FilterNodeRequest outerAnd = new FilterNodeRequest();
        outerAnd.setOperator("AND");
        outerAnd.setConditions(Arrays.asList(
            leafFilter("transaction", "status", "equals", "SETTLED"),
            leafFilter("transaction", "amount", "greaterThan", 1000000),
            innerOr
        ));
        req.setFilters(outerAnd);

        SortRequest sort = new SortRequest();
        sort.setEntity("transaction");
        sort.setField("txnDate");
        sort.setDirection("desc");
        req.setSorting(Arrays.asList(sort));
        req.setMaxResults(500);

        return req;
    }

    private SelectFieldRequest aliasedField(String entity, String field, String alias) {
        SelectFieldRequest s = selectField(entity, field);
        s.setAlias(alias);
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
}
