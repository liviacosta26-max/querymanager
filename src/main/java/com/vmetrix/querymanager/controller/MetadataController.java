package com.vmetrix.querymanager.controller;


import com.vmetrix.querymanager.dto.response.ComparatorsResponse;
import com.vmetrix.querymanager.dto.response.EntityMetadataResponse;
import com.vmetrix.querymanager.service.MetadataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/metadata")
@RequiredArgsConstructor
@Tag(name = "Metadata", description = "Query engine metadata: entities, fields, relationships, and comparators")
public class MetadataController {

    private final MetadataService metadataService;

    @GetMapping("/entities")
    @Operation(
        summary = "List all available entities",
        description = "Returns all entities with their fields, data types, and relationship definitions."
    )
    public ResponseEntity<List<EntityMetadataResponse>> getEntities() {
        return ResponseEntity.ok(metadataService.getAllEntities());
    }

    @GetMapping("/comparators")
    @Operation(
        summary = "List valid comparators by data type",
        description = "Returns the set of valid comparators grouped by column data type (string, number, date, timestamp)."
    )
    public ResponseEntity<ComparatorsResponse> getComparators() {
        return ResponseEntity.ok(metadataService.getComparators());
    }

    @PostMapping("/reload")
    @Operation(
        summary = "Reload metadata cache",
        description = "Forces a reload of all entity/column/relationship metadata from the database without restarting."
    )
    public ResponseEntity<Void> reload() {
        metadataService.reloadCache();
        return ResponseEntity.noContent().build();
    }
}
