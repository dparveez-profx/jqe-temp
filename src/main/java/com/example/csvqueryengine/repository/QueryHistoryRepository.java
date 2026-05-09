package com.example.csvqueryengine.repository;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.model.QueryHistory;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Repository
public class QueryHistoryRepository {

    private final DuckDbConnectionProvider connectionProvider;

    public QueryHistoryRepository(DuckDbConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
        initializeSchema();
    }

    private void initializeSchema() {
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS query_history (
                        id BIGINT PRIMARY KEY,
                        query_text TEXT NOT NULL,
                        executed_at TIMESTAMP NOT NULL,
                        status VARCHAR(50) NOT NULL,
                        error_message TEXT
                    )
                    """);
            stmt.execute("CREATE SEQUENCE IF NOT EXISTS query_history_id_seq");
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize query_history table", e);
        }
    }

    public QueryHistory save(QueryHistory history) {
        String sql = """
                INSERT INTO query_history (id, query_text, executed_at, status, error_message)
                VALUES (nextval('query_history_id_seq'), ?, ?, ?, ?)
                RETURNING id
                """;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, history.queryText());
            ps.setTimestamp(2, Timestamp.from(history.executedAt()));
            ps.setString(3, history.status());
            ps.setString(4, history.errorMessage());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new QueryHistory(
                            rs.getLong("id"),
                            history.queryText(),
                            history.executedAt(),
                            history.status(),
                            history.errorMessage()
                    );
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to save query history", e);
        }
        return history;
    }

    public List<QueryHistory> findRecent(int limit) {
        String sql = "SELECT * FROM query_history ORDER BY executed_at DESC LIMIT ?";
        List<QueryHistory> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch query history", e);
        }
        return results;
    }

    public List<QueryHistory> findAllPaginated(int page, int size) {
        int offset = page * size;
        String sql = "SELECT * FROM query_history ORDER BY executed_at DESC LIMIT ? OFFSET ?";
        List<QueryHistory> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, size);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch paginated query history", e);
        }
        return results;
    }

    public long countAll() {
        String sql = "SELECT COUNT(*) FROM query_history";
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to count query history", e);
        }
        return 0;
    }

    private QueryHistory mapRow(ResultSet rs) throws Exception {
        Timestamp ts = rs.getTimestamp("executed_at");
        return new QueryHistory(
                rs.getLong("id"),
                rs.getString("query_text"),
                ts != null ? ts.toInstant() : null,
                rs.getString("status"),
                rs.getString("error_message")
        );
    }
}
