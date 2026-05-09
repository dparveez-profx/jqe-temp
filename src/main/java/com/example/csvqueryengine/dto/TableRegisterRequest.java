package com.example.csvqueryengine.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

/**
 * Request body for registering a CSV table.
 */
public record TableRegisterRequest(
        @NotBlank(message = "tableName must not be blank")
        String tableName,

        @NotBlank(message = "path must not be blank")
        String path,

        // Optional: map CSV column names to SQL-friendly names
        Map<String, String> columnMappings,

        // If true, overwrite existing registration with same name; if false (default), error on conflict
        Boolean overwrite
) {
    public TableRegisterRequest {
        if (columnMappings == null) {
            columnMappings = Map.of();
        }
        if (overwrite == null) {
            overwrite = false;
        }
    }

    public boolean isOverwrite() {
        return Boolean.TRUE.equals(overwrite);
    }

    /**
     * Convenience factory for simple registration without column mappings or overwrite.
     */
    public static TableRegisterRequest simple(String tableName, String path) {
        return new TableRegisterRequest(tableName, path, null, false);
    }

    /**
     * Convenience factory for registration with column mappings.
     */
    public static TableRegisterRequest withMappings(String tableName, String path, Map<String, String> columnMappings) {
        return new TableRegisterRequest(tableName, path, columnMappings, false);
    }
}
