package com.example.csvqueryengine.dto;

import java.util.Map;

/**
 * Represents information about a table (registered or discovered).
 */
public record TableInfo(
        String name,
        String source,        // "registered" or "discovered"
        String path,
        Map<String, String> columnMappings  // null or empty for discovered
) {
    public static TableInfo registered(String name, String path, Map<String, String> columnMappings) {
        return new TableInfo(name, "registered", path, columnMappings != null ? columnMappings : Map.of());
    }

    public static TableInfo discovered(String name, String path) {
        return new TableInfo(name, "discovered", path, Map.of());
    }
}
