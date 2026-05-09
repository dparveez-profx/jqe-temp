package com.example.csvqueryengine.service;

import com.example.csvqueryengine.dto.CreateApiKeyRequest;
import com.example.csvqueryengine.dto.UpdateApiKeyRequest;
import com.example.csvqueryengine.model.ApiKey;
import com.example.csvqueryengine.repository.ApiKeyRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class ApiKeyService {

    private final ApiKeyRepository repository;

    public ApiKeyService(ApiKeyRepository repository) {
        this.repository = repository;
    }

    public ApiKey create(CreateApiKeyRequest request) {
        String id = UUID.randomUUID().toString();
        String keyValue = UUID.randomUUID().toString();
        ApiKey apiKey = new ApiKey(id, keyValue, request.owner(), request.policyNames(), true, Instant.now());
        repository.save(apiKey);
        return apiKey;
    }

    public Optional<ApiKey> findById(String id) {
        return repository.findById(id);
    }

    public Optional<ApiKey> findByKey(String keyValue) {
        return repository.findByKey(keyValue);
    }

    public List<ApiKey> findAll() {
        return repository.findAll();
    }

    public Optional<ApiKey> update(String id, UpdateApiKeyRequest request) {
        Optional<ApiKey> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        ApiKey updated = existing.get();
        if (request.policyNames() != null) {
            updated = updated.withPolicies(request.policyNames());
        }
        if (request.active() != null) {
            updated = updated.withActive(request.active());
        }
        repository.update(updated);
        return Optional.of(updated);
    }

    public boolean delete(String id) {
        return repository.delete(id);
    }
}
