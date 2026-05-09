package com.example.csvqueryengine.service;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.dto.TableRegisterRequest;
import com.example.csvqueryengine.dto.TableRegisterResponse;
import com.example.csvqueryengine.model.TableRegistration;
import com.example.csvqueryengine.repository.TableRegistrationRepository;
import org.springframework.stereotype.Service;

import java.io.File;
import java.sql.Connection;
import java.sql.Statement;
import java.util.Collection;
import java.util.Map;

@Service
public class TableRegistryService {

    private final DuckDbConnectionProvider connectionProvider;
    private final TableRegistrationRepository repository;

    public TableRegistryService(DuckDbConnectionProvider connectionProvider,
                                TableRegistrationRepository repository) {
        this.connectionProvider = connectionProvider;
        this.repository = repository;
    }

    public TableRegisterResponse register(TableRegisterRequest request) {
        String tableName = normalizeTableName(request.tableName());
        String path = request.path();
        Map<String, String> columnMappings = request.columnMappings();
        boolean overwrite = request.isOverwrite();

        if (repository.existsByName(tableName) && !overwrite) {
            return TableRegisterResponse.conflict(tableName,
                    "Table '" + tableName + "' is already registered. Use overwrite=true to replace.");
        }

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

        try {
            createView(registration);
        } catch (Exception e) {
            return TableRegisterResponse.failure(tableName,
                    "Failed to create view for CSV: " + e.getMessage(), "VIEW_CREATION_FAILED");
        }

        repository.save(registration);
        return TableRegisterResponse.success(tableName, path);
    }

    public TableRegistration getRegistration(String tableName) {
        return repository.findByName(normalizeTableName(tableName)).orElse(null);
    }

    public boolean isRegistered(String tableName) {
        return repository.existsByName(normalizeTableName(tableName));
    }

    public Collection<TableRegistration> getAllRegistrations() {
        return repository.findAll();
    }

    public boolean unregister(String tableName) {
        String normalized = normalizeTableName(tableName);
        boolean removed = repository.delete(normalized);
        if (removed) {
            try (Connection conn = connectionProvider.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.execute("DROP VIEW IF EXISTS " + escapeIdentifier(normalized));
            } catch (Exception e) {
                // Ignore drop errors
            }
        }
        return removed;
    }

    private void createView(TableRegistration reg) throws Exception {
        String viewName = escapeIdentifier(reg.tableName());

        StringBuilder sql = new StringBuilder();
        sql.append("CREATE OR REPLACE VIEW ").append(viewName).append(" AS ");

        if (reg.columnMappings().isEmpty()) {
            sql.append("SELECT * FROM '").append(escapeLiteralPath(reg.path())).append("'");
        } else {
            sql.append("SELECT ");
            boolean first = true;
            for (Map.Entry<String, String> entry : reg.columnMappings().entrySet()) {
                if (!first) sql.append(", ");
                first = false;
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
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private String escapeLiteralPath(String path) {
        return path.replace("'", "''");
    }
}
