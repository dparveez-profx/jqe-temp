package com.example.csvqueryengine.service;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.dto.TableRegisterRequest;
import com.example.csvqueryengine.dto.TableRegisterResponse;
import com.example.csvqueryengine.model.TableRegistration;
import org.springframework.stereotype.Service;

import java.io.File;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages registered CSV tables.
 * Registered tables take precedence over convention-based discovery.
 */
@Service
public class TableRegistryService {

    private final DuckDbConnectionProvider connectionProvider;
    private final Map<String, TableRegistration> registrations = new ConcurrentHashMap<>();

    public TableRegistryService(DuckDbConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    /**
     * Register a CSV table. Creates a DuckDB view for it.
     * Validates that the file exists and can be read.
     * If overwrite is false (default) and table already exists, returns conflict error.
     */
    public TableRegisterResponse register(TableRegisterRequest request) {
        String tableName = normalizeTableName(request.tableName());
        String path = request.path();
        Map<String, String> columnMappings = request.columnMappings();
        boolean overwrite = request.isOverwrite();

        // Check for existing registration
        if (registrations.containsKey(tableName) && !overwrite) {
            return TableRegisterResponse.conflict(tableName,
                    "Table '" + tableName + "' is already registered. Use overwrite=true to replace.");
        }

        // Validate file exists
        File csvFile = new File(path);
        if (!csvFile.exists()) {
            return TableRegisterResponse.failure(tableName,
                    "CSV file not found: " + path, "FILE_NOT_FOUND");
        }
        if (!csvFile.isFile()) {
            return TableRegisterResponse.failure(tableName,
                    "Path is not a file: " + path, "NOT_A_FILE");
        }
        if (!csvFile.canRead()) {
            return TableRegisterResponse.failure(tableName,
                    "Cannot read file: " + path, "FILE_NOT_READABLE");
        }

        TableRegistration registration = new TableRegistration(tableName, path, columnMappings);

        // Try to create the view first (validate columns if mappings specified)
        try {
            createView(registration);
        } catch (Exception e) {
            return TableRegisterResponse.failure(tableName,
                    "Failed to create view for CSV: " + e.getMessage(), "VIEW_CREATION_FAILED");
        }

        // All validations passed - store the registration
        registrations.put(tableName, registration);
        return TableRegisterResponse.success(tableName, path);
    }

    /**
     * Get a registered table by name (case-insensitive).
     */
    public TableRegistration getRegistration(String tableName) {
        return registrations.get(normalizeTableName(tableName));
    }

    /**
     * Check if a table is registered.
     */
    public boolean isRegistered(String tableName) {
        return registrations.containsKey(normalizeTableName(tableName));
    }

    /**
     * Get all registered tables.
     */
    public Collection<TableRegistration> getAllRegistrations() {
        return registrations.values();
    }

    /**
     * Remove a registration.
     */
    public boolean unregister(String tableName) {
        String normalized = normalizeTableName(tableName);
        TableRegistration removed = registrations.remove(normalized);
        if (removed != null) {
            // Drop the view
            try (Connection conn = connectionProvider.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.execute("DROP VIEW IF EXISTS " + escapeIdentifier(normalized));
            } catch (Exception e) {
                // Ignore drop errors
            }
            return true;
        }
        return false;
    }

    private void createView(TableRegistration reg) throws Exception {
        String viewName = escapeIdentifier(reg.tableName());
        String csvPath = escapeLiteral(reg.path());

        StringBuilder sql = new StringBuilder();
        sql.append("CREATE OR REPLACE VIEW ").append(viewName).append(" AS ");

        if (reg.columnMappings().isEmpty()) {
            // Simple case: just select all columns from CSV
            sql.append("SELECT * FROM '").append(escapeLiteralPath(reg.path())).append("'");
        } else {
            // With column mappings: SELECT old AS new, ...
            sql.append("SELECT ");
            boolean first = true;
            for (Map.Entry<String, String> entry : reg.columnMappings().entrySet()) {
                if (!first) sql.append(", ");
                first = false;
                // Use column identifier (double-quoted), not literal string (single-quoted)
                sql.append(escapeIdentifier(entry.getKey())).append(" AS ")
                   .append(escapeIdentifier(entry.getValue()));
            }
            sql.append(" FROM '").append(escapeLiteralPath(reg.path())).append("'");
        }

        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql.toString());
        }
    }

    private String normalizeTableName(String name) {
        return name.toLowerCase().trim();
    }

    private String escapeIdentifier(String identifier) {
        // Simple identifier escaping for DuckDB
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private String escapeLiteral(String literal) {
        return literal.replace("'", "''");
    }

    private String escapeLiteralPath(String path) {
        return path.replace("'", "''");
    }
}
