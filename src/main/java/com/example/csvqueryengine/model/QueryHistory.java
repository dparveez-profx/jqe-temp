package com.example.csvqueryengine.model;

import java.time.Instant;

public record QueryHistory(
        Long id,
        String queryText,
        Instant executedAt,
        String status,
        String errorMessage
) {
    public static QueryHistory of(String queryText, String status) {
        return new QueryHistory(null, queryText, Instant.now(), status, null);
    }

    public static QueryHistory of(String queryText, String status, String errorMessage) {
        return new QueryHistory(null, queryText, Instant.now(), status, errorMessage);
    }
}
