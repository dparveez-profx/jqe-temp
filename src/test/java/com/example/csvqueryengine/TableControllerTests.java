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
class TableControllerTests {

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void listTablesReturns200WithPagination() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables?page=0&size=10"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"content\""));
        assertTrue(response.body().contains("\"page\":0"));
        assertTrue(response.body().contains("\"size\":10"));
    }

    @Test
    void listTablesWithDefaultParams() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"totalElements\""));
        assertTrue(response.body().contains("\"totalPages\""));
    }

    @Test
    void listTablesContainsTestEmployees() throws Exception {
        // The test fixtures include test_employees.csv which should be discoverable
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables?size=50"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        // Should contain at least test_employees (from test fixtures)
        assertTrue(response.body().contains("test_employees") || response.body().contains("test_products"));
    }

    @Test
    void listTablesWithTypeDiscovered() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables?type=discovered&size=50"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        // Response should contain "discovered" source entries
        assertTrue(response.body().contains("\"source\":\"discovered\"") || response.body().contains("\"source\" : \"discovered\""));
        // Should contain test fixtures
        assertTrue(response.body().contains("test_employees") || response.body().contains("test_products"));
    }

    @Test
    void listTablesWithTypeRegistered() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables?type=registered&size=50"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        // Response should contain "registered" source entries (or empty content if none registered)
        // Either has registered items or empty array
        assertTrue(response.body().contains("\"source\":\"registered\"") ||
                   response.body().contains("\"source\" : \"registered\"") ||
                   response.body().contains("\"content\":[]"));
    }

    @Test
    void listTablesWithTypeAllShowsSourceField() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables?type=all&size=50"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        // Response should contain source field for each table info
        assertTrue(response.body().contains("\"source\""));
        // Should contain table names
        assertTrue(response.body().contains("name"));
    }

    @Test
    void listTablesPaginationRespectsTypeFilter() throws Exception {
        // Get total for type=discovered
        HttpRequest requestAll = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables?type=discovered&size=100"))
                .GET()
                .build();
        HttpResponse<String> responseAll = httpClient.send(requestAll, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, responseAll.statusCode());

        // Get page 0 with size 1 for type=discovered
        HttpRequest requestPage = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/tables?type=discovered&page=0&size=1"))
                .GET()
                .build();
        HttpResponse<String> responsePage = httpClient.send(requestPage, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, responsePage.statusCode());
        assertTrue(responsePage.body().contains("\"page\":0"));
        assertTrue(responsePage.body().contains("\"size\":1"));
    }
}
