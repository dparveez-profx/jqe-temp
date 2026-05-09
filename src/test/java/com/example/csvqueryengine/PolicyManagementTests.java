package com.example.csvqueryengine;

import com.example.csvqueryengine.model.Policy;
import com.example.csvqueryengine.service.PolicyService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PolicyManagementTests {

    private static final String ADMIN_KEY = "test-admin-key";

    @LocalServerPort
    private int port;

    @Autowired
    private PolicyService policyService;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void createPolicyReturns201() throws Exception {
        String body = """
                {
                    "name": "analytics-readonly",
                    "tableAccess": {
                        "employees": ["name", "department"],
                        "products": ["id", "name", "price"]
                    }
                }
                """;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode());

        JsonNode json = mapper.readTree(response.body());
        assertEquals("analytics-readonly", json.get("name").asText());
        assertTrue(json.get("tableAccess").has("employees"));
        assertTrue(json.get("tableAccess").has("products"));
        assertEquals(2, json.get("tableAccess").get("employees").size());
        assertEquals(3, json.get("tableAccess").get("products").size());
    }

    @Test
    void createDuplicatePolicyReturns409() throws Exception {
        String body = """
                {
                    "name": "duplicate-policy",
                    "tableAccess": {"t1": ["c1"]}
                }
                """;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> resp1 = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, resp1.statusCode());

        HttpResponse<String> resp2 = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(409, resp2.statusCode());
    }

    @Test
    void listPoliciesReturns200() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().startsWith("["));
    }

    @Test
    void getPolicyByNameReturns200() throws Exception {
        // Create first
        String body = """
                {
                    "name": "get-by-name",
                    "tableAccess": {"orders": ["id", "total"]}
                }
                """;
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());

        // Get
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies/get-by-name"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertEquals("get-by-name", mapper.readTree(response.body()).get("name").asText());
    }

    @Test
    void getNonExistentPolicyReturns404() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies/no-such-policy"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, response.statusCode());
    }

    @Test
    void updatePolicyReturns200() throws Exception {
        // Create
        String createBody = """
                {
                    "name": "updatable-policy",
                    "tableAccess": {"t1": ["c1"]}
                }
                """;
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(createBody))
                .build();
        httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());

        // Update
        String updateBody = """
                {
                    "tableAccess": {"t1": ["c1", "c2"], "t2": ["c3"]}
                }
                """;
        HttpRequest updateReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies/updatable-policy"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .PUT(HttpRequest.BodyPublishers.ofString(updateBody))
                .build();

        HttpResponse<String> response = httpClient.send(updateReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());

        JsonNode json = mapper.readTree(response.body());
        assertTrue(json.get("tableAccess").has("t2"));
        assertEquals(2, json.get("tableAccess").get("t1").size());
    }

    @Test
    void deletePolicyReturns204() throws Exception {
        // Create
        String body = """
                {
                    "name": "deletable-policy",
                    "tableAccess": {"t": ["c"]}
                }
                """;
        HttpRequest createReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        httpClient.send(createReq, HttpResponse.BodyHandlers.ofString());

        // Delete
        HttpRequest deleteReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies/deletable-policy"))
                .header("X-API-Key", ADMIN_KEY)
                .DELETE()
                .build();

        HttpResponse<String> deleteResp = httpClient.send(deleteReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(204, deleteResp.statusCode());

        // Verify gone
        HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies/deletable-policy"))
                .header("X-API-Key", ADMIN_KEY)
                .GET()
                .build();
        HttpResponse<String> getResp = httpClient.send(getReq, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, getResp.statusCode());
    }

    @Test
    void policyWhitelistSemantics_tableNotInPolicyIsNotAllowed() {
        Policy policy = new Policy("test-whitelist", Map.of(
                "employees", List.of("name", "email"),
                "products", List.of("id", "name")
        ));

        assertTrue(policy.isTableAllowed("employees"));
        assertTrue(policy.isTableAllowed("products"));
        assertFalse(policy.isTableAllowed("orders"));
        assertFalse(policy.isTableAllowed("secrets"));
    }

    @Test
    void policyWhitelistSemantics_columnNotInListIsNotAllowed() {
        Policy policy = new Policy("test-col-whitelist", Map.of(
                "employees", List.of("name", "email"),
                "products", List.of("id", "name")
        ));

        assertTrue(policy.isColumnAllowed("employees", "name"));
        assertTrue(policy.isColumnAllowed("employees", "email"));
        assertFalse(policy.isColumnAllowed("employees", "salary"));
        assertFalse(policy.isColumnAllowed("employees", "ssn"));

        assertTrue(policy.isColumnAllowed("products", "id"));
        assertFalse(policy.isColumnAllowed("products", "cost"));
    }

    @Test
    void policyWhitelistSemantics_columnCheckOnNonWhitelistedTableReturnsFalse() {
        Policy policy = new Policy("test-missing-table", Map.of(
                "employees", List.of("name")
        ));

        assertFalse(policy.isColumnAllowed("orders", "id"));
    }

    @Test
    void policyWhitelistSemantics_caseInsensitive() {
        Policy policy = new Policy("test-case", Map.of(
                "employees", List.of("name", "email")
        ));

        assertTrue(policy.isTableAllowed("EMPLOYEES"));
        assertTrue(policy.isColumnAllowed("EMPLOYEES", "NAME"));
        assertTrue(policy.isColumnAllowed("employees", "Email"));
    }

    @Test
    void policyTableAccessNormalizesToLowercase() throws Exception {
        String body = """
                {
                    "name": "normalize-test",
                    "tableAccess": {"EMPLOYEES": ["Name", "EMAIL"]}
                }
                """;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/admin/policies"))
                .header("Content-Type", "application/json")
                .header("X-API-Key", ADMIN_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode());

        JsonNode json = mapper.readTree(response.body());
        assertTrue(json.get("tableAccess").has("employees"));
        String columns = json.get("tableAccess").get("employees").toString();
        assertTrue(columns.contains("name"));
        assertTrue(columns.contains("email"));
    }
}
