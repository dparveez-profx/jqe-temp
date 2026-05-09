package com.example.csvqueryengine;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CsvQueryEngineApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void contextLoads() {
        // Verify Spring context loads successfully
        assertNotNull(applicationContext);
    }

    @Test
    void mainApplicationBeanExists() {
        // Verify the main application bean is registered
        assertNotNull(applicationContext.getBean(CsvQueryEngineApplication.class));
    }

    @Test
    void healthEndpointReturnsUpWithoutApiKey() throws Exception {
        // Health endpoint should be accessible without an API key
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/actuator/health"))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\":\"UP\""),
                "Health endpoint should return UP status");
    }
}
