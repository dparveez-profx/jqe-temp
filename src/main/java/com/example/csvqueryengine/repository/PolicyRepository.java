package com.example.csvqueryengine.repository;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.model.Policy;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.*;

@Repository
public class PolicyRepository {

    private final DuckDbConnectionProvider connectionProvider;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PolicyRepository(DuckDbConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
        initializeSchema();
    }

    private void initializeSchema() {
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS policies (
                        name VARCHAR PRIMARY KEY,
                        table_access TEXT NOT NULL
                    )
                    """);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize policies table", e);
        }
    }

    public void save(Policy policy) {
        String sql = "INSERT INTO policies (name, table_access) VALUES (?, ?)";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, policy.name());
            ps.setString(2, encodeTableAccess(policy.tableAccess()));
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save policy", e);
        }
    }

    public Optional<Policy> findByName(String name) {
        String sql = "SELECT * FROM policies WHERE name = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find policy", e);
        }
        return Optional.empty();
    }

    public List<Policy> findAll() {
        String sql = "SELECT * FROM policies ORDER BY name";
        List<Policy> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to list policies", e);
        }
        return results;
    }

    public boolean update(Policy policy) {
        String sql = "UPDATE policies SET table_access = ? WHERE name = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, encodeTableAccess(policy.tableAccess()));
            ps.setString(2, policy.name());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            throw new RuntimeException("Failed to update policy", e);
        }
    }

    public boolean delete(String name) {
        String sql = "DELETE FROM policies WHERE name = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete policy", e);
        }
    }

    public boolean existsByName(String name) {
        String sql = "SELECT 1 FROM policies WHERE name = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to check policy existence", e);
        }
    }

    private Policy mapRow(ResultSet rs) throws SQLException {
        return new Policy(
                rs.getString("name"),
                decodeTableAccess(rs.getString("table_access"))
        );
    }

    private String encodeTableAccess(Map<String, List<String>> tableAccess) {
        try {
            return objectMapper.writeValueAsString(tableAccess);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize table access", e);
        }
    }

    private Map<String, List<String>> decodeTableAccess(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, List<String>>>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize table access", e);
        }
    }
}
