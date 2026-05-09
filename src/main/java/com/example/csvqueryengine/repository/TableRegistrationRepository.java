package com.example.csvqueryengine.repository;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.model.TableRegistration;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.*;

@Repository
public class TableRegistrationRepository {

    private final DuckDbConnectionProvider connectionProvider;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TableRegistrationRepository(DuckDbConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
        initializeSchema();
    }

    private void initializeSchema() {
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS table_registrations (
                        table_name VARCHAR PRIMARY KEY,
                        path VARCHAR NOT NULL,
                        column_mappings TEXT NOT NULL DEFAULT '{}'
                    )
                    """);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize table_registrations table", e);
        }
    }

    public void save(TableRegistration registration) {
        String sql = """
                INSERT OR REPLACE INTO table_registrations (table_name, path, column_mappings)
                VALUES (?, ?, ?)
                """;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, registration.tableName());
            ps.setString(2, registration.path());
            ps.setString(3, encodeColumnMappings(registration.columnMappings()));
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save table registration", e);
        }
    }

    public Optional<TableRegistration> findByName(String tableName) {
        String sql = "SELECT * FROM table_registrations WHERE table_name = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find table registration", e);
        }
        return Optional.empty();
    }

    public List<TableRegistration> findAll() {
        String sql = "SELECT * FROM table_registrations ORDER BY table_name";
        List<TableRegistration> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to list table registrations", e);
        }
        return results;
    }

    public boolean existsByName(String tableName) {
        String sql = "SELECT 1 FROM table_registrations WHERE table_name = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to check table registration existence", e);
        }
    }

    public boolean delete(String tableName) {
        String sql = "DELETE FROM table_registrations WHERE table_name = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete table registration", e);
        }
    }

    private TableRegistration mapRow(ResultSet rs) throws SQLException {
        return new TableRegistration(
                rs.getString("table_name"),
                rs.getString("path"),
                decodeColumnMappings(rs.getString("column_mappings"))
        );
    }

    private String encodeColumnMappings(Map<String, String> columnMappings) {
        try {
            return objectMapper.writeValueAsString(columnMappings);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize column mappings", e);
        }
    }

    private Map<String, String> decodeColumnMappings(String json) {
        try {
            if (json == null || json.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize column mappings", e);
        }
    }
}
