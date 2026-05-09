package com.example.csvqueryengine.model;

import java.util.List;
import java.util.Map;

/**
 * Access control policy. Maps table names to allowed column lists.
 * Explicit whitelist: a table is accessible only when present in the map,
 * and only the listed columns are accessible for that table.
 */
public record Policy(
        String name,
        Map<String, List<String>> tableAccess
) {
    public Policy {
        if (tableAccess == null) {
            tableAccess = Map.of();
        }
    }

    public boolean isTableAllowed(String tableName) {
        return tableAccess.containsKey(tableName.toLowerCase());
    }

    public boolean isColumnAllowed(String tableName, String columnName) {
        List<String> columns = tableAccess.get(tableName.toLowerCase());
        if (columns == null) {
            return false;
        }
        return columns.stream().anyMatch(c -> c.equalsIgnoreCase(columnName));
    }
}
