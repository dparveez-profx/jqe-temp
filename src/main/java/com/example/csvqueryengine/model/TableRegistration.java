package com.example.csvqueryengine.model;

import java.util.Map;

/**
 * Represents a registered CSV table with optional column mappings.
 * Registered tables take precedence over convention-based discovery.
 */
public record TableRegistration(
        String tableName,
        String path,
        Map<String, String> columnMappings
) {
    public TableRegistration {
        // Ensure columnMappings is never null
        if (columnMappings == null) {
            columnMappings = Map.of();
        }
    }

    /**
     * Create a simple registration without column mappings.
     */
    public static TableRegistration simple(String tableName, String path) {
        return new TableRegistration(tableName, path, Map.of());
    }
}
