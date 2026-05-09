package com.example.csvqueryengine.dto;

/**
 * Response after registering a table.
 */
public record TableRegisterResponse(
        String tableName,
        String path,
        boolean success,
        String message,
        String errorCode
) {
    public static TableRegisterResponse success(String tableName, String path) {
        return new TableRegisterResponse(tableName, path, true, "Table registered successfully", null);
    }

    public static TableRegisterResponse failure(String tableName, String message) {
        return new TableRegisterResponse(tableName, null, false, message, "REGISTRATION_FAILED");
    }

    public static TableRegisterResponse failure(String tableName, String message, String errorCode) {
        return new TableRegisterResponse(tableName, null, false, message, errorCode);
    }

    public static TableRegisterResponse conflict(String tableName, String message) {
        return new TableRegisterResponse(tableName, null, false, message, "TABLE_ALREADY_EXISTS");
    }
}
