package com.example.csvqueryengine.controller;

import com.example.csvqueryengine.dto.PageResponse;
import com.example.csvqueryengine.dto.TableInfo;
import com.example.csvqueryengine.dto.TableRegisterRequest;
import com.example.csvqueryengine.dto.TableRegisterResponse;
import com.example.csvqueryengine.service.TableRegistryService;
import com.example.csvqueryengine.service.TableResolverService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tables")
public class TableController {

    private final TableRegistryService tableRegistryService;
    private final TableResolverService tableResolverService;

    public TableController(TableRegistryService tableRegistryService,
                           TableResolverService tableResolverService) {
        this.tableRegistryService = tableRegistryService;
        this.tableResolverService = tableResolverService;
    }

    @PostMapping("/register")
    public ResponseEntity<TableRegisterResponse> register(@Valid @RequestBody TableRegisterRequest request) {
        TableRegisterResponse response = tableRegistryService.register(request);
        if (response.success()) {
            return ResponseEntity.ok(response);
        } else if ("TABLE_ALREADY_EXISTS".equals(response.errorCode())) {
            return ResponseEntity.status(409).body(response);
        } else if ("FILE_NOT_FOUND".equals(response.errorCode()) ||
                   "NOT_A_FILE".equals(response.errorCode()) ||
                   "FILE_NOT_READABLE".equals(response.errorCode())) {
            return ResponseEntity.badRequest().body(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping
    public ResponseEntity<PageResponse<TableInfo>> listTables(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "all") String type) {

        List<TableInfo> allTables = switch (type.toLowerCase()) {
            case "registered" -> tableResolverService.getRegisteredTableInfos();
            case "discovered" -> tableResolverService.getDiscoveredTableInfos();
            default -> tableResolverService.getAllTableInfos(); // "all"
        };

        long totalElements = allTables.size();
        int fromIndex = Math.min(page * size, allTables.size());
        int toIndex = Math.min(fromIndex + size, allTables.size());
        List<TableInfo> pageContent = allTables.subList(fromIndex, toIndex);

        PageResponse<TableInfo> response = PageResponse.of(pageContent, page, size, totalElements);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{tableName}")
    public ResponseEntity<Void> unregister(@PathVariable String tableName) {
        boolean removed = tableRegistryService.unregister(tableName);
        if (removed) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
