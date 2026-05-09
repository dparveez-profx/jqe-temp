package com.example.csvqueryengine.service;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.dto.TableInfo;
import com.example.csvqueryengine.model.TableRegistration;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Resolves tables for query execution.
 * Precedence: registered > convention
 * 
 * Creates DuckDB views for all known tables so they can be queried.
 */
@Service
public class TableResolverService {

    private final TableRegistryService registryService;
    private final CsvTableDiscoveryService discoveryService;
    private final DuckDbConnectionProvider connectionProvider;

    public TableResolverService(
            TableRegistryService registryService,
            CsvTableDiscoveryService discoveryService,
            DuckDbConnectionProvider connectionProvider) {
        this.registryService = registryService;
        this.discoveryService = discoveryService;
        this.connectionProvider = connectionProvider;
    }

    /**
     * Resolve all tables: registered (first) + convention (only if not registered).
     * Creates DuckDB views for each.
     * Refreshes convention discovery to pick up new files.
     */
    public void resolveAllTables() {
        // Refresh convention discovery to pick up any new CSV files
        discoveryService.refresh();

        // First, create views for all registered tables (these take precedence)
        for (TableRegistration reg : registryService.getAllRegistrations()) {
            try {
                createView(reg.tableName(), reg.path(), reg.columnMappings());
            } catch (Exception e) {
                // Log and continue; one bad registration shouldn't fail all
            }
        }

        // Then, create views for discovered convention CSVs (only if not registered)
        for (Map.Entry<String, Path> entry : discoveryService.getAllDiscovered().entrySet()) {
            String tableName = entry.getKey();
            if (!registryService.isRegistered(tableName)) {
                try {
                    createView(tableName, entry.getValue().toString(), Map.of());
                } catch (Exception e) {
                    // Log and continue
                }
            }
        }
    }

    /**
     * Resolve a specific table name. 
     * Returns true if a view was created or already exists.
     * Refreshes discovery to pick up new files.
     */
    public boolean resolveTable(String tableName) {
        String normalized = tableName.toLowerCase().trim();

        // Refresh discovery to pick up any new CSV files
        discoveryService.refresh();

        // Check registered first
        if (registryService.isRegistered(normalized)) {
            TableRegistration reg = registryService.getRegistration(normalized);
            try {
                createView(reg.tableName(), reg.path(), reg.columnMappings());
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        // Check convention discovery
        if (discoveryService.hasTable(normalized)) {
            Path csvPath = discoveryService.getCsvPath(normalized);
            try {
                createView(normalized, csvPath.toString(), Map.of());
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        return false;
    }

    private void createView(String tableName, String path, Map<String, String> columnMappings) throws Exception {
        String viewName = escapeIdentifier(tableName);

        StringBuilder sql = new StringBuilder();
        sql.append("CREATE OR REPLACE VIEW ").append(viewName).append(" AS ");

        if (columnMappings.isEmpty()) {
            sql.append("SELECT * FROM '").append(escapeLiteralPath(path)).append("'");
        } else {
            sql.append("SELECT ");
            boolean first = true;
            for (Map.Entry<String, String> entry : columnMappings.entrySet()) {
                if (!first) sql.append(", ");
                first = false;
                // Use column identifier (double-quoted), not literal string (single-quoted)
                sql.append(escapeIdentifier(entry.getKey())).append(" AS ")
                   .append(escapeIdentifier(entry.getValue()));
            }
            sql.append(" FROM '").append(escapeLiteralPath(path)).append("'");
        }

        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql.toString());
        }
    }

    private String escapeIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private String escapeLiteralPath(String path) {
        return path.replace("'", "''");
    }

    private String escapeLiteral(String literal) {
        return literal.replace("'", "''");
    }

    /**
     * Get all available table names: registered (first) + discovered (not overlapping).
     */
    public List<String> getAllTableNames() {
        return getAllTableInfos().stream().map(TableInfo::name).toList();
    }

    /**
     * Get info for all registered tables.
     */
    public List<TableInfo> getRegisteredTableInfos() {
        discoveryService.refresh();
        List<TableInfo> result = new ArrayList<>();
        for (TableRegistration reg : registryService.getAllRegistrations()) {
            result.add(TableInfo.registered(reg.tableName(), reg.path(), reg.columnMappings()));
        }
        return result;
    }

    /**
     * Get info for all discovered (convention) tables that are not registered.
     */
    public List<TableInfo> getDiscoveredTableInfos() {
        discoveryService.refresh();
        List<TableInfo> result = new ArrayList<>();
        for (Map.Entry<String, Path> entry : discoveryService.getAllDiscovered().entrySet()) {
            String tableName = entry.getKey();
            if (!registryService.isRegistered(tableName)) {
                result.add(TableInfo.discovered(tableName, entry.getValue().toString()));
            }
        }
        return result;
    }

    /**
     * Get info for all tables: registered (first) + discovered (non-overlapping).
     */
    public List<TableInfo> getAllTableInfos() {
        discoveryService.refresh();
        List<TableInfo> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        // Registered tables first
        for (TableRegistration reg : registryService.getAllRegistrations()) {
            result.add(TableInfo.registered(reg.tableName(), reg.path(), reg.columnMappings()));
            seen.add(reg.tableName());
        }

        // Then discovered (only if not registered)
        for (Map.Entry<String, Path> entry : discoveryService.getAllDiscovered().entrySet()) {
            String tableName = entry.getKey();
            if (!seen.contains(tableName)) {
                result.add(TableInfo.discovered(tableName, entry.getValue().toString()));
                seen.add(tableName);
            }
        }
        return result;
    }
}
