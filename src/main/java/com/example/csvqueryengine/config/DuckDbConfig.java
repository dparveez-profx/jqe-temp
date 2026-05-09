package com.example.csvqueryengine.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

@Configuration
public class DuckDbConfig {

    @Bean
    public DuckDbConnectionProvider connectionProvider() {
        // File-based DuckDB for query history persistence
        return new DuckDbConnectionProvider("jdbc:duckdb:./data/query_history.duckdb");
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
