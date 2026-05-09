package com.example.csvqueryengine.controller;

import com.example.csvqueryengine.dto.*;
import com.example.csvqueryengine.model.ApiKey;
import com.example.csvqueryengine.model.Policy;
import com.example.csvqueryengine.service.ApiKeyService;
import com.example.csvqueryengine.service.PolicyService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final ApiKeyService apiKeyService;
    private final PolicyService policyService;

    public AdminController(ApiKeyService apiKeyService, PolicyService policyService) {
        this.apiKeyService = apiKeyService;
        this.policyService = policyService;
    }

    // ---- API Key endpoints ----

    @PostMapping("/api-keys")
    public ResponseEntity<ApiKeyResponse> createApiKey(@Valid @RequestBody CreateApiKeyRequest request) {
        ApiKey apiKey = apiKeyService.create(request);
        return ResponseEntity
                .created(URI.create("/admin/api-keys/" + apiKey.id()))
                .body(ApiKeyResponse.from(apiKey));
    }

    @GetMapping("/api-keys")
    public ResponseEntity<List<ApiKeyResponse>> listApiKeys() {
        List<ApiKeyResponse> keys = apiKeyService.findAll().stream()
                .map(ApiKeyResponse::from)
                .toList();
        return ResponseEntity.ok(keys);
    }

    @GetMapping("/api-keys/{id}")
    public ResponseEntity<ApiKeyResponse> getApiKey(@PathVariable String id) {
        return apiKeyService.findById(id)
                .map(k -> ResponseEntity.ok(ApiKeyResponse.from(k)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/api-keys/{id}")
    public ResponseEntity<ApiKeyResponse> updateApiKey(@PathVariable String id,
                                                       @Valid @RequestBody UpdateApiKeyRequest request) {
        return apiKeyService.update(id, request)
                .map(k -> ResponseEntity.ok(ApiKeyResponse.from(k)))
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/api-keys/{id}")
    public ResponseEntity<Void> deleteApiKey(@PathVariable String id) {
        if (apiKeyService.delete(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    // ---- Policy endpoints ----

    @PostMapping("/policies")
    public ResponseEntity<PolicyResponse> createPolicy(@Valid @RequestBody CreatePolicyRequest request) {
        try {
            Policy policy = policyService.create(request);
            return ResponseEntity
                    .created(URI.create("/admin/policies/" + policy.name()))
                    .body(PolicyResponse.from(policy));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(409).body(
                    new PolicyResponse(request.name(), request.tableAccess()));
        }
    }

    @GetMapping("/policies")
    public ResponseEntity<List<PolicyResponse>> listPolicies() {
        List<PolicyResponse> policies = policyService.findAll().stream()
                .map(PolicyResponse::from)
                .toList();
        return ResponseEntity.ok(policies);
    }

    @GetMapping("/policies/{name}")
    public ResponseEntity<PolicyResponse> getPolicy(@PathVariable String name) {
        return policyService.findByName(name)
                .map(p -> ResponseEntity.ok(PolicyResponse.from(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/policies/{name}")
    public ResponseEntity<PolicyResponse> updatePolicy(@PathVariable String name,
                                                       @Valid @RequestBody UpdatePolicyRequest request) {
        return policyService.update(name, request)
                .map(p -> ResponseEntity.ok(PolicyResponse.from(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/policies/{name}")
    public ResponseEntity<Void> deletePolicy(@PathVariable String name) {
        if (policyService.delete(name)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
