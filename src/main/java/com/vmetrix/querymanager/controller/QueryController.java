package com.vmetrix.querymanager.controller;

import com.vmetrix.querymanager.dto.request.QueryRequest;
import com.vmetrix.querymanager.dto.response.QueryBuildResponse;
import com.vmetrix.querymanager.dto.response.QueryExecuteResponse;
import com.vmetrix.querymanager.dto.response.ValidationResponse;
import com.vmetrix.querymanager.service.QueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/query")
@RequiredArgsConstructor
@Tag(name = "Query", description = "Dynamic SQL query generation and execution")
public class QueryController {

    private final QueryService queryService;

    @PostMapping("/build")
    @Operation(
        summary = "Build SQL from a high-level query specification",
        description = "Translates a logical query (entities + fields + filters) into SQL with bind parameters. Never executes."
    )
    public ResponseEntity<QueryBuildResponse> build(@Valid @RequestBody QueryRequest request) {
        return ResponseEntity.ok(queryService.build(request));
    }

    @PostMapping("/validate")
    @Operation(
        summary = "Validate a query specification",
        description = "Validates entities, fields, comparator compatibility, and filter tree structure. Returns structured errors."
    )
    public ResponseEntity<ValidationResponse> validate(@Valid @RequestBody QueryRequest request) {
        ValidationResponse response = queryService.validate(request);
        return response.isValid()
                ? ResponseEntity.ok(response)
                : ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/execute")
    @Operation(
        summary = "Build and execute a query against H2",
        description = "Generates the SQL and runs it against the embedded database, returning actual rows."
    )
    public ResponseEntity<QueryExecuteResponse> execute(@Valid @RequestBody QueryRequest request) {
        return ResponseEntity.ok(queryService.execute(request));
    }
}
