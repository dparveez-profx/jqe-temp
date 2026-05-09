package com.example.csvqueryengine;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.example.csvqueryengine.dto.CreateApiKeyRequest;
import com.example.csvqueryengine.model.ApiKey;
import com.example.csvqueryengine.service.ApiKeyService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiKeyAuthTests {

    private static final String ADMIN_KEY = "test-admin-key";

    @LocalServerPort
    private int port;

    @Autowired
    private ApiKeyService apiKeyService;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void requestWithoutApiKeyReturns401() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/history"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(401, response.statusCode());
    }

    @Test
    void requestWithInvalidApiKeyReturns401() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/history"))
                .header("X-API-Key", "invalid-key-12345")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(401, response.statusCode());
    }

    @Test
    void requestWithAdminKeyToNonAdminEndpointReturns200() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/history"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
    }

    @Test
    void requestWithAdminKeyToAdminEndpointReturns200() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
    }

    @Test
    void requestWithUserKeyToNonAdminEndpointReturns200() throws Exception {
        ApiKey userKey = apiKeyService.create(new CreateApiKeyRequest("auth-test-user", Set.of()));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/history"))
                .header("X-API-Key", userKey.key())
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
    }

    @Test
    void requestWithUserKeyToAdminEndpointReturns403() throws Exception {
        ApiKey userKey = apiKeyService.create(new CreateApiKeyRequest("auth-test-blocked", Set.of()));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("X-API-Key", userKey.key())
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(403, response.statusCode());
    }

    @Test
    void requestWithInactiveKeyReturns401() throws Exception {
        ApiKey userKey = apiKeyService.create(new CreateApiKeyRequest("inactive-user", Set.of()));
        apiKeyService.update(userKey.id(),
                new com.example.csvqueryengine.dto.UpdateApiKeyRequest(null, false));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/query/history"))
                .header("X-API-Key", userKey.key())
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(401, response.statusCode());
    }

    @Test
    void healthEndpointAccessibleWithoutApiKey() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/actuator/health"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
    }
}
