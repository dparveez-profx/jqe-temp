package com.example.csvqueryengine.repository;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.model.ApiKey;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.*;

@Repository
public class ApiKeyRepository {

    private final DuckDbConnectionProvider connectionProvider;

    public ApiKeyRepository(DuckDbConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
        initializeSchema();
    }

    private void initializeSchema() {
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS api_keys (
                        id VARCHAR PRIMARY KEY,
                        key_value VARCHAR NOT NULL UNIQUE,
                        owner VARCHAR NOT NULL,
                        policy_names VARCHAR NOT NULL DEFAULT '',
                        active BOOLEAN NOT NULL DEFAULT TRUE,
                        created_at TIMESTAMP NOT NULL
                    )
                    """);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize api_keys table", e);
        }
    }

    public void save(ApiKey apiKey) {
        String sql = """
                INSERT INTO api_keys (id, key_value, owner, policy_names, active, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, apiKey.id());
            ps.setString(2, apiKey.key());
            ps.setString(3, apiKey.owner());
            ps.setString(4, encodePolicyNames(apiKey.policyNames()));
            ps.setBoolean(5, apiKey.active());
            ps.setTimestamp(6, Timestamp.from(apiKey.createdAt()));
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to save API key", e);
        }
    }

    public Optional<ApiKey> findById(String id) {
        String sql = "SELECT * FROM api_keys WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find API key by id", e);
        }
        return Optional.empty();
    }

    public Optional<ApiKey> findByKey(String keyValue) {
        String sql = "SELECT * FROM api_keys WHERE key_value = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, keyValue);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to find API key by key value", e);
        }
        return Optional.empty();
    }

    public List<ApiKey> findAll() {
        String sql = "SELECT * FROM api_keys ORDER BY created_at DESC";
        List<ApiKey> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to list API keys", e);
        }
        return results;
    }

    public void update(ApiKey apiKey) {
        String sql = """
                UPDATE api_keys SET policy_names = ?, active = ?
                WHERE id = ?
                """;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, encodePolicyNames(apiKey.policyNames()));
            ps.setBoolean(2, apiKey.active());
            ps.setString(3, apiKey.id());
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to update API key", e);
        }
    }

    public boolean delete(String id) {
        String sql = "DELETE FROM api_keys WHERE id = ?";
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete API key", e);
        }
    }

    private ApiKey mapRow(ResultSet rs) throws SQLException {
        return new ApiKey(
                rs.getString("id"),
                rs.getString("key_value"),
                rs.getString("owner"),
                decodePolicyNames(rs.getString("policy_names")),
                rs.getBoolean("active"),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private String encodePolicyNames(Set<String> policyNames) {
        if (policyNames == null || policyNames.isEmpty()) {
            return "";
        }
        return String.join(",", policyNames);
    }

    private Set<String> decodePolicyNames(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return Set.of();
        }
        return new LinkedHashSet<>(Arrays.asList(encoded.split(",")));
    }
}
