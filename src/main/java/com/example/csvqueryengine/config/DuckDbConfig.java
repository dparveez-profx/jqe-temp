package com.example.csvqueryengine.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Configuration
public class DuckDbConfig {

    @Value("${csv.query-engine.db-path:./data/csv_query_engine.duckdb}")
    private String dbPath;

    @Bean
    public DuckDbConnectionProvider connectionProvider() {
        String url = (dbPath == null || dbPath.isBlank())
                ? "jdbc:duckdb:"
                : "jdbc:duckdb:" + dbPath;
        return new DuckDbConnectionProvider(url);
    }

    public static class DuckDbConnectionProvider {
        private final String url;

        public DuckDbConnectionProvider(String url) {
            this.url = url;
        }

        public Connection getConnection() throws SQLException {
            return DriverManager.getConnection(url);
        }
    }
}
