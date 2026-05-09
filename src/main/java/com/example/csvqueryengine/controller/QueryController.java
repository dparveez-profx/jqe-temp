package com.example.csvqueryengine.controller;

import com.example.csvqueryengine.dto.PageResponse;
import com.example.csvqueryengine.dto.QueryRequest;
import com.example.csvqueryengine.dto.QueryResult;
import com.example.csvqueryengine.model.QueryHistory;
import com.example.csvqueryengine.repository.QueryHistoryRepository;
import com.example.csvqueryengine.service.QueryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/query")
public class QueryController {

    private final QueryService queryService;
    private final QueryHistoryRepository historyRepository;

    public QueryController(QueryService queryService,
                           QueryHistoryRepository historyRepository) {
        this.queryService = queryService;
        this.historyRepository = historyRepository;
    }

    @PostMapping("/execute")
    public ResponseEntity<QueryResult> execute(@Valid @RequestBody QueryRequest request) {
        QueryResult result = queryService.execute(request);
        if (result.success()) {
            return ResponseEntity.ok(result);
        } else {
            // Invalid query - return 400 with error details
            return ResponseEntity.badRequest().body(result);
        }
    }

    @GetMapping("/history")
    public ResponseEntity<PageResponse<QueryHistory>> listHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        List<QueryHistory> history = historyRepository.findAllPaginated(page, size);
        long totalElements = historyRepository.countAll();
        PageResponse<QueryHistory> response = PageResponse.of(history, page, size, totalElements);
        return ResponseEntity.ok(response);
    }
}
