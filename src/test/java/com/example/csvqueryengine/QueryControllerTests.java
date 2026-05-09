package com.example.csvqueryengine;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class QueryControllerTests {

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void executeValidQueryReturns200WithResults() throws Exception {
        String body = "{\"query\": \"SELECT 1 AS value\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/execute"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"success\":true"));
        assertTrue(response.body().contains("\"columns\""));
        assertTrue(response.body().contains("\"rows\""));
    }

    @Test
    void executeInvalidQueryReturns400WithError() throws Exception {
        // Invalid SQL - returns 400 with error message
        String body = "{\"query\": \"NOT VALID SQL $$$\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/execute"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("\"success\":false"));
        assertTrue(response.body().contains("\"error\""));
    }

    @Test
    void executeEmptyQueryReturns400() throws Exception {
        // Empty query should fail validation
        String body = "{\"query\": \"\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/execute"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(400, response.statusCode());
    }

    @Test
    void executeQueryAgainstCsvTable() throws Exception {
        // Query the test_employees CSV table (from test fixtures)
        String body = "{\"query\": \"SELECT COUNT(*) AS cnt FROM test_employees\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/execute"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"success\":true"));
        assertTrue(response.body().contains("test_employees") || response.body().contains("cnt"));
    }

    @Test
    void executeQueryWithWhereClause() throws Exception {
        // Query with filtering on test_products CSV (from test fixtures)
        String body = "{\"query\": \"SELECT name, price FROM test_products WHERE category = 'Electronics'\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/execute"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"success\":true"));
    }

    @Test
    void listHistoryReturns200WithPagination() throws Exception {
        // First, execute a query to ensure there's at least one history entry
        String body = "{\"query\": \"SELECT 1\"}";
        HttpRequest execRequest = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/execute"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        httpClient.send(execRequest, HttpResponse.BodyHandlers.ofString());

        // Now fetch history
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/history?page=0&size=10"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"content\""));
        assertTrue(response.body().contains("\"page\":0"));
        assertTrue(response.body().contains("\"size\":10"));
    }

    @Test
    void listHistoryWithDefaultParams() throws Exception {
        // Fetch history with default pagination params
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/history"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        // Should have pagination fields
        assertTrue(response.body().contains("\"totalElements\""));
        assertTrue(response.body().contains("\"totalPages\""));
    }
}
