package com.example.csvqueryengine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiKeyManagementTests {

    private static final String ADMIN_KEY = "test-admin-key";

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void createApiKeyReturns201() throws Exception {
        String body = "{\"owner\": \"test-team-1\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode());

        JsonNode json = mapper.readTree(response.body());
        assertNotNull(json.get("id").asText());
        assertNotNull(json.get("key").asText());
        assertEquals("test-team-1", json.get("owner").asText());
        assertTrue(json.get("active").asBoolean());
    }

    @Test
    void createApiKeyWithPolicies() throws Exception {
        String body = "{\"owner\": \"team-with-policies\", \"policyNames\": [\"policy-a\", \"policy-b\"]}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode());

        JsonNode json = mapper.readTree(response.body());
        assertEquals("team-with-policies", json.get("owner").asText());
        assertTrue(json.get("policyNames").isArray());
        assertEquals(2, json.get("policyNames").size());
    }

    @Test
    void listApiKeysReturns200() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().startsWith("["));
    }

    @Test
    void getApiKeyByIdReturns200() throws Exception {
        // Create a key first
        String body = "{\"owner\": \"get-by-id-team\"}";
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> createResp = httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());
        String id = mapper.readTree(createResp.body()).get("id").asText();

        // Fetch by ID
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys/" + id))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertEquals("get-by-id-team", mapper.readTree(response.body()).get("owner").asText());
    }

    @Test
    void getNonExistentApiKeyReturns404() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys/nonexistent-id"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, response.statusCode());
    }

    @Test
    void updateApiKeyPolicies() throws Exception {
        // Create key
        String body = "{\"owner\": \"update-policies-team\"}";
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> createResp = httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());
        String id = mapper.readTree(createResp.body()).get("id").asText();

        // Update with policies
        String updateBody = "{\"policyNames\": [\"new-policy\"]}";
        HttpRequest updateReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys/" + id))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .PUT(HttpRequest.BodyPublishers.ofString(updateBody))
                .build();

        HttpResponse<String> updateResp = httpClient.send(updateReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, updateResp.statusCode());

        JsonNode json = mapper.readTree(updateResp.body());
        assertTrue(json.get("policyNames").toString().contains("new-policy"));
    }

    @Test
    void deactivateApiKey() throws Exception {
        // Create key
        String body = "{\"owner\": \"deactivate-team\"}";
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> createResp = httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());
        String id = mapper.readTree(createResp.body()).get("id").asText();

        // Deactivate
        String updateBody = "{\"active\": false}";
        HttpRequest updateReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys/" + id))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .PUT(HttpRequest.BodyPublishers.ofString(updateBody))
                .build();

        HttpResponse<String> updateResp = httpClient.send(updateReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, updateResp.statusCode());
        assertFalse(mapper.readTree(updateResp.body()).get("active").asBoolean());
    }

    @Test
    void deleteApiKeyReturns204() throws Exception {
        // Create key
        String body = "{\"owner\": \"delete-team\"}";
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> createResp = httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());
        String id = mapper.readTree(createResp.body()).get("id").asText();

        // Delete
        HttpRequest deleteReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys/" + id))
                .header("X-API-Key", ADMIN_KEY)
                .DELETE()
                .build();

        HttpResponse<String> deleteResp = httpClient.send(deleteReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(204, deleteResp.statusCode());

        // Verify it's gone
        HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys/" + id))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();
        HttpResponse<String> getResp = httpClient.send(getReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, getResp.statusCode());
    }

    @Test
    void deleteNonExistentApiKeyReturns404() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys/nonexistent"))
                .header("X-API-Key", ADMIN_KEY)
                .DELETE()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, response.statusCode());
    }

    @Test
    void createApiKeyWithBlankOwnerReturns400() throws Exception {
        String body = "{\"owner\": \"\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/api-keys"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(400, response.statusCode());
    }
}
