package com.example.csvqueryengine.service;

import com.example.csvqueryengine.config.DuckDbConfig.DuckDbConnectionProvider;
import com.example.csvqueryengine.dto.QueryRequest;
import com.example.csvqueryengine.dto.QueryResult;
import com.example.csvqueryengine.model.QueryHistory;
import com.example.csvqueryengine.repository.QueryHistoryRepository;
import io.trino.sql.parser.ParsingException;
import io.trino.sql.parser.SqlParser;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Service
public class QueryService {

    private final SqlParser sqlParser;
    private final QueryHistoryRepository historyRepository;
    private final TableResolverService tableResolverService;
    private final DuckDbConnectionProvider connectionProvider;

    public QueryService(QueryHistoryRepository historyRepository,
                        TableResolverService tableResolverService,
                        DuckDbConnectionProvider connectionProvider) {
        this.sqlParser = new SqlParser();
        this.historyRepository = historyRepository;
        this.tableResolverService = tableResolverService;
        this.connectionProvider = connectionProvider;
    }

    /**
     * Executes a query against DuckDB after resolving CSV tables.
     * Returns QueryResult with data for valid queries, or error for invalid.
     */
    public QueryResult execute(QueryRequest request) {
        String query = request.query();
        String status;
        String errorMessage = null;
        QueryResult result;

        // Resolve tables first (creates DuckDB views for CSVs)
        tableResolverService.resolveAllTables();

        // Validate with Trino parser
        try {
            sqlParser.createStatement(query);
            status = "VALIDATED";
        } catch (ParsingException e) {
            status = "INVALID";
            errorMessage = e.getMessage();
            result = QueryResult.error(errorMessage);
            historyRepository.save(QueryHistory.of(query, status, errorMessage));
            return result;
        } catch (Exception e) {
            status = "ERROR";
            errorMessage = e.getMessage();
            result = QueryResult.error(errorMessage);
            historyRepository.save(QueryHistory.of(query, status, errorMessage));
            return result;
        }

        // Execute against DuckDB
        try (Connection conn = connectionProvider.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            // Extract columns
            ResultSetMetaData meta = rs.getMetaData();
            List<String> columns = new ArrayList<>();
            int colCount = meta.getColumnCount();
            for (int i = 1; i <= colCount; i++) {
                columns.add(meta.getColumnLabel(i));
            }

            // Extract rows
            List<List<Object>> rows = new ArrayList<>();
            while (rs.next()) {
                List<Object> row = new ArrayList<>();
                for (int i = 1; i <= colCount; i++) {
                    row.add(rs.getObject(i));
                }
                rows.add(row);
            }

            result = QueryResult.of(columns, rows);
            status = "EXECUTED";
            historyRepository.save(QueryHistory.of(query, status, null));

        } catch (Exception e) {
            status = "EXECUTION_ERROR";
            errorMessage = e.getMessage();
            result = QueryResult.error(errorMessage);
            historyRepository.save(QueryHistory.of(query, status, errorMessage));
        }

        return result;
    }
}
