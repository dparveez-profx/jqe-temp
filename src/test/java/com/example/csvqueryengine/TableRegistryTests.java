package com.example.csvqueryengine;

import com.example.csvqueryengine.dto.TableRegisterRequest;
import com.example.csvqueryengine.dto.TableRegisterResponse;
import com.example.csvqueryengine.service.CsvTableDiscoveryService;
import com.example.csvqueryengine.service.TableRegistryService;
import com.example.csvqueryengine.service.TableResolverService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URISyntaxException;
import java.nio.file.Paths;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TableRegistryTests {

    @Autowired
    private TableRegistryService tableRegistryService;

    @Autowired
    private CsvTableDiscoveryService csvTableDiscoveryService;

    @Autowired
    private TableResolverService tableResolverService;

    private String testResourcePath(String filename) {
        try {
            return Paths.get(getClass().getResource("/testdata/" + filename).toURI()).toString();
        } catch (URISyntaxException e) {
            throw new RuntimeException("Failed to resolve test resource: " + filename, e);
        }
    }

    @Test
    void registryServiceExists() {
        assertNotNull(tableRegistryService);
    }

    @Test
    void discoveryServiceExists() {
        assertNotNull(csvTableDiscoveryService);
    }

    @Test
    void resolverServiceExists() {
        assertNotNull(tableResolverService);
    }

    @Test
    void registerTableWithSimplePath() {
        TableRegisterRequest request = TableRegisterRequest.simple(
                "test_table",
                testResourcePath("test_employees.csv")
        );
        TableRegisterResponse response = tableRegistryService.register(request);

        assertTrue(response.success());
        assertEquals("test_table", response.tableName());
        assertTrue(tableRegistryService.isRegistered("test_table"));
    }

    @Test
    void registerTableWithColumnMapping() {
        TableRegisterRequest request = TableRegisterRequest.withMappings(
                "mapped_table",
                testResourcePath("test_employees.csv"),
                Map.of("first_name", "given_name")
        );
        TableRegisterResponse response = tableRegistryService.register(request);

        assertTrue(response.success());
        assertEquals("mapped_table", response.tableName());
    }

    @Test
    void registerNonExistentPathFails() {
        // Registration fails for non-existent paths
        TableRegisterRequest request = TableRegisterRequest.simple(
                "nonexistent_file_table",
                "/nonexistent/path/that/does/not/exist.csv"
        );
        TableRegisterResponse response = tableRegistryService.register(request);

        assertFalse(response.success());
        assertEquals("FILE_NOT_FOUND", response.errorCode());
        assertFalse(tableRegistryService.isRegistered("nonexistent_file_table"));
    }

    @Test
    void registerExistingTableWithoutOverwriteFails() {
        // First registration succeeds
        TableRegisterRequest request1 = TableRegisterRequest.simple(
                "duplicate_table",
                testResourcePath("test_employees.csv")
        );
        TableRegisterResponse response1 = tableRegistryService.register(request1);
        assertTrue(response1.success());

        // Second registration without overwrite fails
        TableRegisterRequest request2 = TableRegisterRequest.simple(
                "duplicate_table",
                testResourcePath("test_products.csv")
        );
        TableRegisterResponse response2 = tableRegistryService.register(request2);

        assertFalse(response2.success());
        assertEquals("TABLE_ALREADY_EXISTS", response2.errorCode());
        assertEquals("duplicate_table", response2.tableName());
    }

    @Test
    void registerExistingTableWithOverwriteSucceeds() {
        // First registration
        TableRegisterRequest request1 = TableRegisterRequest.simple(
                "overwrite_table",
                testResourcePath("test_employees.csv")
        );
        TableRegisterResponse response1 = tableRegistryService.register(request1);
        assertTrue(response1.success());

        // Second registration with overwrite=true succeeds
        TableRegisterRequest request2 = new TableRegisterRequest(
                "overwrite_table",
                testResourcePath("test_products.csv"),
                null,
                true  // overwrite
        );
        TableRegisterResponse response2 = tableRegistryService.register(request2);

        assertTrue(response2.success());
        assertEquals("overwrite_table", response2.tableName());
    }

    @Test
    void registerNonReadableFileFails() {
        // Try to register a directory (not a file) - use /tmp which is a directory
        TableRegisterRequest request = TableRegisterRequest.simple(
                "not_a_file_table",
                "/tmp"
        );
        TableRegisterResponse response = tableRegistryService.register(request);

        assertFalse(response.success());
        assertEquals("NOT_A_FILE", response.errorCode());
    }

    @Test
    void unregisterTable() {
        TableRegisterRequest request = TableRegisterRequest.simple(
                "to_delete",
                testResourcePath("test_products.csv")
        );
        tableRegistryService.register(request);
        assertTrue(tableRegistryService.isRegistered("to_delete"));

        boolean removed = tableRegistryService.unregister("to_delete");
        assertTrue(removed);
        assertFalse(tableRegistryService.isRegistered("to_delete"));
    }

    @Test
    void unregisterNonExistentReturnsFalse() {
        boolean removed = tableRegistryService.unregister("nonexistent_table_xyz");
        assertFalse(removed);
    }

    @Test
    void registeredTakesPrecedence() {
        // Register a table with a name that might conflict with convention
        TableRegisterRequest request = TableRegisterRequest.simple(
                "precedence_test",
                testResourcePath("test_employees.csv")
        );
        tableRegistryService.register(request);

        // The registry should have it
        assertTrue(tableRegistryService.isRegistered("precedence_test"));
        assertNotNull(tableRegistryService.getRegistration("precedence_test"));
    }
}
