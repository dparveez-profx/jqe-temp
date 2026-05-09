package com.example.csvqueryengine.dto;

import java.util.List;

/**
 * Result of a query execution.
 * For success: columns and rows are populated, error is null.
 * For error: error message is populated, columns/rows are empty.
 */
public record QueryResult(
        boolean success,
        List<String> columns,
        List<List<Object>> rows,
        int rowCount,
        String error
) {
    /**
     * Create a successful query result with data.
     */
    public static QueryResult of(List<String> columns, List<List<Object>> rows) {
        return new QueryResult(
                true,
                columns != null ? columns : List.of(),
                rows != null ? rows : List.of(),
                rows != null ? rows.size() : 0,
                null
        );
    }

    /**
     * Create an error result.
     */
    public static QueryResult error(String errorMessage) {
        return new QueryResult(
                false,
                List.of(),
                List.of(),
                0,
                errorMessage
        );
    }

    /**
     * Empty successful result (no rows, no error).
     */
    public static QueryResult empty() {
        return new QueryResult(true, List.of(), List.of(), 0, null);
    }
}
